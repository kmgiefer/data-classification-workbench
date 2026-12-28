package com.kmgiefer.workbench.dataset;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import com.kmgiefer.workbench.TestcontainersConfiguration;
import com.kmgiefer.workbench.classification.Classification;
import com.kmgiefer.workbench.classification.Recommendation;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ColumnReviewApiTest {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private DatasetRepository datasets;

	private long datasetId;

	private long columnId;

	@BeforeEach
	void createAColumnRecommendedAsContact() {
		datasets.deleteAllInBatch();
		Dataset dataset = new Dataset("Customers", null, "customers.csv", 10, 1);
		dataset.addColumn(new DatasetColumn("email", InferredType.STRING, 0, List.of("ana@example.com"),
				new Recommendation(Classification.CONTACT, new BigDecimal("0.90"), List.of("Because"))));
		datasets.save(dataset);
		datasetId = dataset.getId();
		columnId = dataset.getColumns().getFirst().getId();
	}

	@ParameterizedTest
	@CsvSource(nullValues = "null", textBlock = """
			ACCEPT, null,      ACCEPTED, CONTACT
			REJECT, null,      REJECTED, null
			MODIFY, PERSONAL,  MODIFIED, PERSONAL
			MODIFY, CONTACT,   ACCEPTED, CONTACT
			""")
	void storesTheDecision(String decision, String classification, String status, String expected) {
		String result = """
				{ "id": %d, "name": "email", "reviewStatus": "%s", "finalClassification": %s,
				  "effectiveClassification": %3$s, "recommendation": { "classification": "CONTACT" } }
				""".formatted(columnId, status, quote(expected));

		assertThat(review(body(decision, classification))).hasStatusOk().bodyJson().isLenientlyEqualTo(result);
		assertThat(mvc.get().uri("/api/datasets/{id}", datasetId)).bodyJson()
			.isLenientlyEqualTo("{ \"columns\": [ %s ] }".formatted(result));
	}

	@Test
	void aLaterDecisionReplacesAnEarlierOne() {
		review(body("MODIFY", "PERSONAL"));
		review(body("REJECT", null));

		assertThat(review(body("ACCEPT", null))).hasStatusOk()
			.bodyJson()
			.isLenientlyEqualTo("""
					{ "reviewStatus": "ACCEPTED", "finalClassification": "CONTACT" }""");
	}

	@Test
	void reviewedColumnsNoLongerCountAsPending() {
		review(body("REJECT", null));

		assertThat(mvc.get().uri("/api/datasets")).bodyJson().isLenientlyEqualTo("""
				{ "items": [{ "pendingReviewCount": 0, "classifications": [] }] }""");
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			{}                                                       | decision       | must not be null
			{ "decision": "MODIFY" }                                 | classification | is required when the decision is MODIFY
			{ "decision": "ACCEPT", "classification": "PERSONAL" }   | classification | is only allowed when the decision is MODIFY
			""")
	void explainsAnIncompleteDecision(String body, String field, String message) {
		assertThat(review(body)).hasStatus(400)
			.hasContentTypeCompatibleWith("application/problem+json")
			.bodyJson()
			.isLenientlyEqualTo("""
					{ "code": "INVALID_REQUEST", "errors": [{ "field": "%s", "message": "%s" }] }
					""".formatted(field, message));
		assertThat(mvc.get().uri("/api/datasets/{id}", datasetId)).bodyJson()
			.extractingPath("$.columns[0].reviewStatus")
			.isEqualTo("PENDING");
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "not json", "{ \"decision\": \"MAYBE\" }",
			"{ \"decision\": \"MODIFY\", \"classification\": \"SECRET\" }", "{ \"decision\": 0 }" })
	void rejectsABodyItCannotRead(String body) {
		assertThat(review(body)).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("INVALID_REQUEST");
	}

	@Test
	void reportsAMissingColumn() {
		assertThat(mvc.put()
			.uri("/api/columns/999999/review")
			.contentType(MediaType.APPLICATION_JSON)
			.content(body("ACCEPT", null))).hasStatus(404)
			.bodyJson()
			.isLenientlyEqualTo("""
					{ "code": "NOT_FOUND", "detail": "Column 999999 was not found." }""");
	}

	private MvcTestResult review(String body) {
		return mvc.put()
			.uri("/api/columns/{id}/review", columnId)
			.contentType(MediaType.APPLICATION_JSON)
			.content(body)
			.exchange();
	}

	private static String body(String decision, String classification) {
		return """
				{ "decision": "%s", "classification": %s }""".formatted(decision, quote(classification));
	}

	private static String quote(String value) {
		return value == null ? "null" : "\"" + value + "\"";
	}

}
