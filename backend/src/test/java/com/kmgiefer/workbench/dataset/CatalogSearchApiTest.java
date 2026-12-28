package com.kmgiefer.workbench.dataset;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.util.List;

import com.jayway.jsonpath.JsonPath;
import com.kmgiefer.workbench.TestcontainersConfiguration;
import com.kmgiefer.workbench.classification.Classification;
import com.kmgiefer.workbench.classification.Recommendation;
import com.kmgiefer.workbench.ingestion.InferredType;
import com.kmgiefer.workbench.tag.Tag;
import com.kmgiefer.workbench.tag.TagColor;
import com.kmgiefer.workbench.tag.TagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CatalogSearchApiTest {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private DatasetRepository datasets;

	@Autowired
	private TagRepository tags;

	private long gdprId;

	private long customersId;

	@BeforeEach
	void createDatasets() {
		datasets.deleteAllInBatch();
		tags.deleteAllInBatch();
		Tag gdpr = tags.save(new Tag("gdpr", TagColor.BLUE));
		gdprId = gdpr.getId();

		DatasetColumn email = column("email", Classification.CONTACT);
		email.replaceTags(List.of(gdpr));
		customersId = save("Customers", "From the CRM", email, column("city", Classification.GEOGRAPHIC));

		DatasetColumn salary = column("salary", Classification.FINANCIAL);
		salary.reject();
		DatasetColumn alias = column("alias", Classification.GENERAL);
		alias.classifyAs(Classification.CONTACT);
		save("Staff 100%", null, salary, alias);

		save("Orders_2026", "Shop orders", column("total", Classification.FINANCIAL));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			custom   | Customers
			CUSTOM   | Customers
			crm      | Customers
			EMAIL    | Customers
			o        | Customers, Orders_2026
			' crm '  | Customers
			100%     | Staff 100%
			%        | Staff 100%
			_        | Orders_2026
			\\       | ''
			nothing  | ''
			' '      | 'Customers, Staff 100%, Orders_2026'
			""")
	void searchesNamesDescriptionsAndColumnNames(String text, String expected) {
		MvcTestResult result = mvc.get().uri("/api/datasets").param("q", text).exchange();

		assertThat(names(result)).containsExactlyInAnyOrder(split(expected));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			CONTACT    | Customers, Staff 100%
			GEOGRAPHIC | Customers
			FINANCIAL  | Orders_2026
			GENERAL    | ''
			""")
	void filtersByWhatEachColumnIsClassifiedAsNow(String classification, String expected) {
		MvcTestResult result = mvc.get().uri("/api/datasets").param("classification", classification).exchange();

		assertThat(names(result)).containsExactlyInAnyOrder(split(expected));
	}

	@Test
	void filtersByTag() {
		assertThat(names(mvc.get().uri("/api/datasets?tagId=" + gdprId).exchange())).containsExactly("Customers");
		assertThat(names(mvc.get().uri("/api/datasets?tagId=999999").exchange())).isEmpty();
	}

	@Test
	void combinesFiltersAndCountsOnlyMatches() {
		assertThat(names(mvc.get().uri("/api/datasets?classification=CONTACT&q=staff").exchange()))
			.containsExactly("Staff 100%");
		assertThat(names(mvc.get().uri("/api/datasets?q=staff&tagId=" + gdprId).exchange())).isEmpty();
		assertThat(mvc.get().uri("/api/datasets?classification=CONTACT&size=1&page=1")).bodyJson()
			.isLenientlyEqualTo("""
					{ "items": [{ "name": "Customers", "columnCount": 2 }], "totalItems": 2, "totalPages": 2 }""");
	}

	@ParameterizedTest
	@CsvSource({ "classification, SECRET", "tagId, abc", "q, a\0b" })
	void rejectsInvalidFilters(String parameter, String value) {
		assertThat(mvc.get().uri("/api/datasets").param(parameter, value)).hasStatus(400);
	}

	@Test
	void editsTheNameAndDescription() {
		assertThat(patch(customersId, "{ \"name\": \" Clients \", \"description\": \" New \" }")).hasStatusOk()
			.bodyJson()
			.isLenientlyEqualTo("""
					{ "name": "Clients", "description": "New", "columns": [{ "name": "email" }, { "name": "city" }] }""");
	}

	@Test
	void leavesOutFieldsThatAreNotSentAndClearsABlankDescription() {
		assertThat(patch(customersId, "{ \"name\": \"Clients\" }")).bodyJson().isLenientlyEqualTo("""
				{ "name": "Clients", "description": "From the CRM" }""");
		assertThat(patch(customersId, "{ \"description\": \" \" }")).bodyJson().isLenientlyEqualTo("""
				{ "name": "Clients", "description": null }""");
	}

	@Test
	void editingReturnsWhatLaterRequestsReturn() throws Exception {
		String edited = patch(customersId, "{ \"name\": \"Clients\" }").getResponse().getContentAsString();

		assertThat(mvc.get().uri("/api/datasets/{id}", customersId)).bodyText().isEqualTo(edited);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			{ "name": "  " }            | name        | must not be blank
			{ "name": "a\\u0000b" }     | name        | must not contain null characters
			{ "description": "\\u0000" } | description | must not contain null characters
			""")
	void explainsAnInvalidEdit(String body, String field, String message) {
		assertThat(patch(customersId, body)).hasStatus(400).bodyJson().isLenientlyEqualTo("""
				{ "code": "INVALID_REQUEST", "errors": [{ "field": "%s", "message": "%s" }] }
				""".formatted(field, message));
	}

	@Test
	void reportsAMissingDataset() {
		assertThat(patch(999999, "{ \"name\": \"a\" }")).hasStatus(404);
	}

	private MvcTestResult patch(long id, String body) {
		return mvc.patch()
			.uri("/api/datasets/{id}", id)
			.contentType(MediaType.APPLICATION_JSON)
			.content(body)
			.exchange();
	}

	private long save(String name, String description, DatasetColumn... columns) {
		Dataset dataset = new Dataset(name, description, "file.csv", 10, 1);
		List.of(columns).forEach(dataset::addColumn);
		return datasets.save(dataset).getId();
	}

	private static DatasetColumn column(String name, Classification recommended) {
		return new DatasetColumn(name, InferredType.STRING, 0, List.of(),
				new Recommendation(recommended, new BigDecimal("0.90"), List.of()));
	}

	private static String[] split(String names) {
		return names.isEmpty() ? new String[0] : names.split(", ");
	}

	private static List<String> names(MvcTestResult result) {
		assertThat(result).hasStatusOk();
		try {
			return JsonPath.read(result.getResponse().getContentAsString(), "$.items[*].name");
		}
		catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
