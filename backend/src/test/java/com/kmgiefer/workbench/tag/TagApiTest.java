package com.kmgiefer.workbench.tag;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.UnsupportedEncodingException;
import java.util.Arrays;
import java.util.List;

import com.jayway.jsonpath.JsonPath;
import com.kmgiefer.workbench.TestcontainersConfiguration;
import com.kmgiefer.workbench.classification.Classification;
import com.kmgiefer.workbench.classification.Recommendation;
import com.kmgiefer.workbench.dataset.Dataset;
import com.kmgiefer.workbench.dataset.DatasetColumn;
import com.kmgiefer.workbench.dataset.DatasetRepository;
import com.kmgiefer.workbench.ingestion.InferredType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class TagApiTest {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private TagRepository tags;

	@Autowired
	private DatasetRepository datasets;

	private long datasetId;

	private long columnId;

	@BeforeEach
	void createAColumn() {
		datasets.deleteAllInBatch();
		tags.deleteAllInBatch();
		Dataset dataset = new Dataset("Customers", null, "customers.csv", 10, 1);
		dataset.addColumn(new DatasetColumn("email", InferredType.STRING, 0, List.of(),
				new Recommendation(Classification.GENERAL, null, List.of())));
		datasets.save(dataset);
		datasetId = dataset.getId();
		columnId = dataset.getColumns().getFirst().getId();
	}

	@Test
	void createsATag() {
		MvcTestResult result = send("POST", "/api/tags", "{ \"name\": \"  GDPR \", \"color\": \"BLUE\" }");

		long id = tags.findAll().getFirst().getId();
		assertThat(result).hasStatus(201).bodyJson().isStrictlyEqualTo("""
				{ "id": %d, "name": "GDPR", "color": "BLUE" }""".formatted(id));
		assertThat(result).headers().hasValue("Location", "http://localhost/api/tags/" + id);
	}

	@Test
	void listsTagsByNameWithHowOftenEachIsUsed() {
		long legacy = tag("legacy");
		tag("Archive");
		assign(legacy);

		assertThat(mvc.get().uri("/api/tags")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
				[{ "name": "Archive", "color": "GRAY", "columnCount": 0 },
				 { "name": "legacy", "color": "GRAY", "columnCount": 1 }]
				""");
	}

	@Test
	void changesATagEverywhereItIsUsed() {
		long id = tag("gdpr");
		assign(id);

		assertThat(send("PUT", "/api/tags/" + id, "{ \"name\": \"GDPR\", \"color\": \"RED\" }")).hasStatusOk();

		assertThat(mvc.get().uri("/api/datasets/{id}", datasetId)).bodyJson()
			.isLenientlyEqualTo("{ \"columns\": [{ \"tags\": [{ \"name\": \"GDPR\", \"color\": \"RED\" }] }] }");
	}

	@Test
	void deletingATagRemovesItFromColumns() {
		long id = tag("gdpr");
		assign(id);

		assertThat(mvc.delete().uri("/api/tags/{id}", id)).hasStatus(204);

		assertThat(columnTags()).isEmpty();
	}

	@Test
	void refusesADuplicateNameIgnoringCase() {
		tag("gdpr");
		long other = tag("other");
		String duplicate = "{ \"name\": \"GDPR\", \"color\": \"RED\" }";

		for (MvcTestResult result : List.of(send("POST", "/api/tags", duplicate),
				send("PUT", "/api/tags/" + other, duplicate))) {
			assertThat(result).hasStatus(409).bodyJson().isLenientlyEqualTo("""
					{ "code": "CONFLICT", "detail": "A tag named 'GDPR' already exists." }""");
		}
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			{ "color": "RED" }                    | name  | must not be blank
			{ "name": "   ", "color": "RED" }     | name  | must not be blank
			{ "name": "a\\u0000b", "color": "RED" } | name | must not contain null characters
			{ "name": "gdpr" }                    | color | must not be null
			""")
	void explainsAnInvalidTag(String body, String field, String message) {
		assertThat(send("POST", "/api/tags", body)).hasStatus(400).bodyJson().isLenientlyEqualTo("""
				{ "code": "INVALID_REQUEST", "errors": [{ "field": "%s", "message": "%s" }] }
				""".formatted(field, message));
	}

	@Test
	void limitsTheNameLength() {
		String body = "{ \"name\": \"%s\", \"color\": \"RED\" }";

		assertThat(send("POST", "/api/tags", body.formatted("x".repeat(50)))).hasStatus(201);
		assertThat(send("POST", "/api/tags", body.formatted("x".repeat(51)))).hasStatus(400);
	}

	@Test
	void reportsAMissingTag() {
		assertThat(send("PUT", "/api/tags/999999", "{ \"name\": \"a\", \"color\": \"RED\" }")).hasStatus(404);
		assertThat(mvc.delete().uri("/api/tags/999999")).hasStatus(404)
			.bodyJson()
			.extractingPath("$.detail")
			.isEqualTo("Tag 999999 was not found.");
	}

	@Test
	void replacesTheTagsOnAColumn() {
		long gdpr = tag("gdpr");
		long legacy = tag("legacy");
		long verified = tag("Verified");

		assertThat(assign(gdpr, legacy)).hasStatusOk();
		assertThat(assign(verified, gdpr, gdpr)).hasStatusOk()
			.bodyJson()
			.isLenientlyEqualTo("""
					{ "id": %d, "name": "email", "tags": [{ "name": "gdpr" }, { "name": "Verified" }] }
					""".formatted(columnId));
		assertThat(columnTags()).containsExactly("gdpr", "Verified");

		assertThat(assign()).hasStatusOk();
		assertThat(columnTags()).isEmpty();
	}

	@Test
	void refusesUnknownTagsAndKeepsTheCurrentOnes() {
		long gdpr = tag("gdpr");
		assign(gdpr);

		assertThat(assign(gdpr, 999999)).hasStatus(400).bodyJson().isLenientlyEqualTo("""
				{ "code": "INVALID_REQUEST",
				  "errors": [{ "field": "tagIds", "message": "contains a tag that does not exist" }] }
				""");
		assertThat(columnTags()).containsExactly("gdpr");
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{ \"tagIds\": null }", "{ \"tagIds\": [null] }", "{ \"tagIds\": \"x\" }" })
	void rejectsAnInvalidAssignment(String body) {
		assertThat(send("PUT", "/api/columns/" + columnId + "/tags", body)).hasStatus(400);
	}

	@Test
	void reportsAMissingColumn() {
		assertThat(send("PUT", "/api/columns/999999/tags", "{ \"tagIds\": [] }")).hasStatus(404);
	}

	private long tag(String name) {
		return tags.save(new Tag(name, TagColor.GRAY)).getId();
	}

	private MvcTestResult assign(long... tagIds) {
		return send("PUT", "/api/columns/" + columnId + "/tags",
				"{ \"tagIds\": %s }".formatted(Arrays.toString(tagIds)));
	}

	private List<String> columnTags() {
		MvcTestResult result = mvc.get().uri("/api/datasets/{id}", datasetId).exchange();
		try {
			return JsonPath.read(result.getResponse().getContentAsString(),
					"$.columns[0].tags[*].name");
		}
		catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private MvcTestResult send(String method, String uri, String body) {
		return mvc.method(HttpMethod.valueOf(method))
			.uri(uri)
			.contentType(MediaType.APPLICATION_JSON)
			.content(body)
			.exchange();
	}

}
