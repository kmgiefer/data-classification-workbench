package com.kmgiefer.workbench.dataset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.jayway.jsonpath.JsonPath;
import com.kmgiefer.workbench.TestcontainersConfiguration;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Not transactional, so requests commit and load data exactly as they do in production. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DatasetApiTest {

	private static final String SMALL_CSV = "id,email\n1,ana@example.com\n2,\n";

	@Autowired
	private MockMvcTester mvc;

	@MockitoSpyBean
	private DatasetRepository datasets;

	@Autowired
	private JdbcClient jdbc;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@BeforeEach
	void removeDatasets() {
		datasets.deleteAllInBatch();
	}

	@Test
	void uploadReturnsTheProfiledAndClassifiedDataset() throws Exception {
		MvcTestResult result = upload("people.csv", SMALL_CSV);

		assertThat(result).hasStatus(HttpStatus.CREATED);
		int id = read(result, "$.id");
		assertThat(result).headers().hasValue("Location", "http://localhost/api/datasets/" + id);
		assertThat(result).bodyJson().isLenientlyEqualTo("""
				{
				  "name": "people", "description": null, "originalFilename": "people.csv",
				  "fileSizeBytes": 30, "rowCount": 2,
				  "columns": [
				    { "position": 0, "name": "id", "inferredType": "INTEGER", "nullCount": 0,
				      "sampleValues": ["1", "2"], "reviewStatus": "PENDING",
				      "recommendation": { "classification": "GENERAL", "score": null },
				      "effectiveClassification": "GENERAL", "tags": [] },
				    { "position": 1, "name": "email", "inferredType": "STRING", "nullCount": 1,
				      "sampleValues": ["ana@example.com"], "reviewStatus": "PENDING",
				      "recommendation": { "classification": "CONTACT", "score": 0.99, "reasons": [
				        "Column name contains 'email'",
				        "100% of checked values look like email addresses"] },
				      "finalClassification": null, "effectiveClassification": "CONTACT", "tags": [] }
				  ]
				}
				""");
	}

	@Test
	void detailMatchesTheUploadResponse() throws Exception {
		MvcTestResult uploaded = upload("people.csv", SMALL_CSV);

		assertThat(mvc.get().uri("/api/datasets/{id}", (int) read(uploaded, "$.id"))).hasStatusOk()
			.bodyText()
			.isEqualTo(uploaded.getResponse().getContentAsString());
	}

	@Test
	void uploadUsesTheGivenNameAndDescription() {
		assertThat(mvc.post()
			.uri("/api/datasets")
			.multipart()
			.file(csv("people.csv", SMALL_CSV))
			.param("name", "  Customers ")
			.param("description", "From the CRM")).hasStatus(HttpStatus.CREATED)
			.bodyJson()
			.isLenientlyEqualTo("""
					{ "name": "Customers", "description": "From the CRM" }""");
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			C:\\Users\\ana\\people.csv | people.csv | people
			/tmp/people.CSV            | people.csv | people
			archive.2024.csv           | archive.2024.csv | archive.2024
			.csv                       | .csv | .csv
			''                         | upload.csv | upload
			""")
	void derivesASafeNameFromTheFilename(String sent, String filename, String name) throws Exception {
		MvcTestResult result = upload(sent, SMALL_CSV);

		assertThat(result).hasStatus(HttpStatus.CREATED);
		assertThat(JsonPath.<String>read(body(result), "$.originalFilename")).isEqualToIgnoringCase(filename);
		assertThat(JsonPath.<String>read(body(result), "$.name")).isEqualTo(name);
	}

	@Test
	void shortensAVeryLongFilename() throws Exception {
		MvcTestResult result = upload("x".repeat(400) + ".csv", SMALL_CSV);

		assertThat(result).hasStatus(HttpStatus.CREATED);
		assertThat(JsonPath.<String>read(body(result), "$.name")).hasSize(150);
	}

	@Test
	void shortensAFilenameWithoutSplittingACharacter() throws Exception {
		MvcTestResult result = upload("x".repeat(149) + "😀.csv", SMALL_CSV);

		assertThat(result).hasStatus(HttpStatus.CREATED);
		assertThat(JsonPath.<String>read(body(result), "$.name")).isEqualTo("x".repeat(149));
	}

	@Test
	void locationLeavesOutTheQueryString() throws Exception {
		MvcTestResult result = mvc.post()
			.uri("/api/datasets?name=Customers")
			.multipart()
			.file(csv("people.csv", SMALL_CSV))
			.exchange();

		assertThat(result).headers().hasValue("Location", "http://localhost/api/datasets/" + read(result, "$.id"));
	}

	@Test
	void storesNothingWhenReadingTheResultBackFails() {
		doThrow(new IllegalStateException("connection lost")).when(datasets).findById(any());

		assertThat(upload("people.csv", SMALL_CSV)).hasStatus(500);

		assertThat(datasets.count()).isZero();
	}

	@ParameterizedTest
	@CsvSource({ "customers.csv, 40, 14", "transactions.csv, 60, 9" })
	void acceptsTheSampleFiles(String file, int rows, int columns) throws Exception {
		MvcTestResult result = upload(file, sample(file));

		assertThat(result).hasStatus(HttpStatus.CREATED);
		assertThat((int) read(result, "$.rowCount")).isEqualTo(rows);
		assertThat((int) read(result, "$.columns.length()")).isEqualTo(columns);
	}

	@Test
	void rejectsAMalformedFileWithLineNumbersAndStoresNothing() throws Exception {
		assertThat(upload("malformed.csv", sample("malformed.csv"))).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
			.hasContentTypeCompatibleWith("application/problem+json")
			.bodyJson()
			.isLenientlyEqualTo("""
					{
					  "title": "Malformed CSV", "status": 422, "code": "CSV_MALFORMED",
					  "detail": "The file could not be read as CSV.",
					  "errors": [
					    { "line": 3, "message": "Expected 4 columns but found 3" },
					    { "line": 5, "message": "Expected 4 columns but found 5" }
					  ]
					}
					""");
		assertThat(datasets.count()).isZero();
	}

	@Test
	void rejectsAnEmptyFile() {
		assertProblem(upload("empty.csv", ""), 422, "CSV_MALFORMED", "The file is empty.");
	}

	@Test
	void rejectsARequestWithoutAFile() {
		assertProblem(mvc.post().uri("/api/datasets").multipart().exchange(), 400, "INVALID_REQUEST",
				"Required part 'file' is not present.");
	}

	@Test
	void rejectsABodyThatIsNotAnUploadForm() {
		assertProblem(mvc.post().uri("/api/datasets").contentType("text/csv").content(SMALL_CSV).exchange(), 400,
				"INVALID_REQUEST", "Send the file as multipart/form-data in a part named 'file'.");
	}

	@Test
	void reportsInvalidFields() {
		MvcTestResult result = mvc.post()
			.uri("/api/datasets")
			.multipart()
			.file(csv("people.csv", SMALL_CSV))
			.param("name", "x".repeat(151))
			.param("description", "a\0b")
			.exchange();

		assertThat(result).hasStatus(400)
			.bodyJson()
			.isLenientlyEqualTo("""
					{
					  "code": "INVALID_REQUEST",
					  "errors": [
					    { "field": "name", "message": "size must be between 0 and 150" },
					    { "field": "description", "message": "must not contain null characters" }
					  ]
					}
					""");
	}

	@Test
	void listsNewestFirstWithColumnSummaries() throws Exception {
		upload("first.csv", SMALL_CSV);
		int second = read(upload("second.csv", "email,phone,salary\na,b,c\n"), "$.id");
		jdbc.sql("""
				UPDATE dataset_column SET review_status = 'MODIFIED', final_classification = 'PERSONAL',
				    reviewed_at = now() WHERE dataset_id = :id AND name = 'email'
				""").param("id", second).update();
		jdbc.sql("""
				UPDATE dataset_column SET review_status = 'REJECTED', reviewed_at = now()
				WHERE dataset_id = :id AND name = 'salary'
				""").param("id", second).update();

		assertThat(mvc.get().uri("/api/datasets")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
				{
				  "items": [
				    { "name": "second", "rowCount": 1, "columnCount": 3, "pendingReviewCount": 1,
				      "classifications": ["PERSONAL", "CONTACT"] },
				    { "name": "first", "rowCount": 2, "columnCount": 2, "pendingReviewCount": 2,
				      "classifications": ["CONTACT", "GENERAL"] }
				  ],
				  "page": 0, "size": 20, "totalItems": 2, "totalPages": 1
				}
				""");
	}

	@Test
	void splitsTheListIntoPages() {
		for (int i = 1; i <= 3; i++) {
			upload("file" + i + ".csv", SMALL_CSV);
		}

		assertThat(mvc.get().uri("/api/datasets?page=1&size=2")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
				{ "items": [{ "name": "file1" }], "page": 1, "size": 2, "totalItems": 3, "totalPages": 2 }
				""");
	}

	@ParameterizedTest
	@ValueSource(strings = { "page=-1", "size=0", "size=101", "page=abc", "page=2147483647" })
	void rejectsInvalidPaging(String query) {
		assertThat(mvc.get().uri("/api/datasets?" + query)).hasStatus(400)
			.bodyJson()
			.extractingPath("$.code")
			.isEqualTo("INVALID_REQUEST");
	}

	@Test
	void listingMoreDatasetsNeedsNoMoreQueries() {
		upload("one.csv", SMALL_CSV);
		long forOne = countStatements("/api/datasets");
		for (int i = 0; i < 4; i++) {
			upload("more" + i + ".csv", SMALL_CSV);
		}

		assertThat(countStatements("/api/datasets")).isEqualTo(forOne);
	}

	@Test
	void showingMoreColumnsNeedsNoMoreQueries() throws Exception {
		int narrow = read(upload("narrow.csv", "a\n1\n"), "$.id");
		int wide = read(upload("wide.csv", "a,b,c,d,e,f\n1,2,3,4,5,6\n"), "$.id");

		assertThat(countStatements("/api/datasets/" + wide)).isEqualTo(countStatements("/api/datasets/" + narrow));
	}

	@Test
	void deletesADatasetAndItsColumns() throws Exception {
		int id = read(upload("people.csv", SMALL_CSV), "$.id");

		assertThat(mvc.delete().uri("/api/datasets/{id}", id)).hasStatus(HttpStatus.NO_CONTENT);

		assertThat(mvc.get().uri("/api/datasets/{id}", id)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(jdbc.sql("SELECT count(*) FROM dataset_column").query(Long.class).single()).isZero();
	}

	@Test
	void reportsAMissingDataset() {
		assertProblem(mvc.get().uri("/api/datasets/999999").exchange(), 404, "NOT_FOUND",
				"Dataset 999999 was not found.");
		assertProblem(mvc.delete().uri("/api/datasets/999999").exchange(), 404, "NOT_FOUND",
				"Dataset 999999 was not found.");
	}

	private long countStatements(String uri) {
		Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
		statistics.setStatisticsEnabled(true);
		statistics.clear();
		assertThat(mvc.get().uri(uri)).hasStatusOk();
		return statistics.getPrepareStatementCount();
	}

	private static void assertProblem(MvcTestResult result, int status, String code, String detail) {
		assertThat(result).hasStatus(status).hasContentTypeCompatibleWith("application/problem+json");
		assertThat(result).bodyJson().extractingPath("$.code").isEqualTo(code);
		assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo(detail);
	}

	private MvcTestResult upload(String filename, String content) {
		return mvc.post().uri("/api/datasets").multipart().file(csv(filename, content)).exchange();
	}

	private static MockMultipartFile csv(String filename, String content) {
		return new MockMultipartFile("file", filename, "text/csv", content.getBytes(StandardCharsets.UTF_8));
	}

	private static String sample(String filename) throws IOException {
		return Files.readString(Path.of("../samples", filename));
	}

	private static int read(MvcTestResult result, String path) throws Exception {
		return JsonPath.<Integer>read(body(result), path);
	}

	private static String body(MvcTestResult result) throws Exception {
		return result.getResponse().getContentAsString();
	}

}
