package com.kmgiefer.workbench.dataset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kmgiefer.workbench.TestcontainersConfiguration;
import com.kmgiefer.workbench.classification.Classification;
import com.kmgiefer.workbench.ingestion.InferredType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Uses plain SQL, so it proves the database rejects bad data whatever the Java code does. */
@DataJpaTest
@Import(TestcontainersConfiguration.class)
class DatasetSchemaTest {

	@Autowired
	private JdbcClient jdbc;

	private long datasetId;

	@BeforeEach
	void createDataset() {
		datasetId = jdbc.sql("""
				INSERT INTO dataset (name, original_filename, file_size_bytes, row_count, created_at, updated_at)
				VALUES ('Customers', 'customers.csv', 10, 1, now(), now()) RETURNING id
				""").query(Long.class).single();
	}

	@ParameterizedTest
	@CsvSource({ "PENDING,", "REJECTED,", "ACCEPTED, CONTACT", "MODIFIED, PERSONAL" })
	void acceptsConsistentReviewStates(String status, String finalClassification) {
		insertReviewed(status, finalClassification);

		assertThat(jdbc.sql("SELECT count(*) FROM dataset_column").query(Long.class).single()).isEqualTo(1);
	}

	@ParameterizedTest
	@CsvSource({ "PENDING, CONTACT", "REJECTED, CONTACT", "ACCEPTED,", "ACCEPTED, PERSONAL", "MODIFIED,",
			"MODIFIED, CONTACT" })
	void rejectsInconsistentReviewStates(String status, String finalClassification) {
		assertThatThrownBy(() -> insertReviewed(status, finalClassification))
			.isInstanceOf(DataIntegrityViolationException.class)
			.hasMessageContaining("dataset_column_review_consistent");
	}

	@ParameterizedTest
	@CsvSource({ "PENDING,, now", "REJECTED,,", "ACCEPTED, CONTACT,", "MODIFIED, PERSONAL," })
	void rejectsAReviewTimeThatDisagreesWithTheStatus(String status, String finalClassification, String reviewedAt) {
		assertThatThrownBy(() -> insert(0, "email", "STRING", "CONTACT", status, finalClassification, reviewedAt))
			.isInstanceOf(DataIntegrityViolationException.class)
			.hasMessageContaining("dataset_column_reviewed_at_consistent");
	}

	@ParameterizedTest
	@EnumSource
	void allowsEveryInferredType(InferredType type) {
		insert(0, "email", type.name(), "CONTACT", "PENDING", null, null);
	}

	@ParameterizedTest
	@EnumSource
	void allowsEveryClassification(Classification classification) {
		insert(0, "email", "STRING", classification.name(), "ACCEPTED", classification.name(), "now");
	}

	@ParameterizedTest
	@CsvSource({ "0, phone, dataset_column_position_unique", "1, email, dataset_column_name_unique" })
	void rejectsDuplicateColumns(int position, String name, String constraint) {
		insert(0, "email", "STRING", "CONTACT", "PENDING", null, null);

		assertThatThrownBy(() -> insert(position, name, "STRING", "CONTACT", "PENDING", null, null))
			.isInstanceOf(DataIntegrityViolationException.class)
			.hasMessageContaining(constraint);
	}

	@Test
	void rejectsMoreThanFiveSampleValues() {
		insert(0, "email", "STRING", "CONTACT", "PENDING", null, null);

		assertThatThrownBy(
				() -> jdbc.sql("UPDATE dataset_column SET sample_values = '{a,b,c,d,e,f}'").update())
			.isInstanceOf(DataIntegrityViolationException.class)
			.hasMessageContaining("dataset_column_sample_limit");
	}

	@Test
	void databaseErrorsDoNotRevealStoredValues() {
		insert(0, "email", "STRING", "CONTACT", "PENDING", null, null);
		jdbc.sql("UPDATE dataset_column SET sample_values = '{ana@example.com}'").update();

		assertThatThrownBy(() -> jdbc.sql("UPDATE dataset_column SET position = -1").update())
			.isInstanceOf(DataIntegrityViolationException.class)
			.hasMessageNotContaining("ana@example.com");
	}

	/** Every column here is recommended CONTACT and has a review time that fits its status. */
	private void insertReviewed(String status, String finalClassification) {
		insert(0, "email", "STRING", "CONTACT", status, finalClassification,
				status.equals("PENDING") ? null : "now");
	}

	private void insert(int position, String name, String type, String recommended, String status,
			String finalClassification, String reviewedAt) {
		jdbc.sql("""
				INSERT INTO dataset_column (dataset_id, position, name, inferred_type, null_count, sample_values,
				    recommended_classification, recommendation_reasons, review_status, final_classification, reviewed_at)
				VALUES (:datasetId, :position, :name, :type, 0, '{}', :recommended, '{}', :status,
				    :finalClassification, CAST(:reviewedAt AS timestamptz))
				""")
			.param("datasetId", datasetId)
			.param("position", position)
			.param("name", name)
			.param("type", type)
			.param("recommended", recommended)
			.param("status", status)
			.param("finalClassification", finalClassification)
			.param("reviewedAt", reviewedAt)
			.update();
	}

}
