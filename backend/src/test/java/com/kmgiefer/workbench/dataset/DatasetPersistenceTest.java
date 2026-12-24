package com.kmgiefer.workbench.dataset;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import com.kmgiefer.workbench.TestcontainersConfiguration;
import com.kmgiefer.workbench.classification.Classification;
import com.kmgiefer.workbench.classification.Recommendation;
import com.kmgiefer.workbench.ingestion.InferredType;
import com.kmgiefer.workbench.tag.Tag;
import com.kmgiefer.workbench.tag.TagColor;
import com.kmgiefer.workbench.tag.TagRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class DatasetPersistenceTest {

	@Autowired
	private DatasetRepository datasets;

	@Autowired
	private TagRepository tags;

	@Autowired
	private EntityManager entityManager;

	@Test
	void savesAndReloadsADatasetWithItsColumns() {
		Long id = datasets.save(customers()).getId();
		flushAndClear();

		Dataset reloaded = datasets.findById(id).orElseThrow();

		assertThat(reloaded.getName()).isEqualTo("Customers");
		assertThat(reloaded.getCreatedAt()).isNotNull();
		assertThat(reloaded.getColumns()).extracting(DatasetColumn::getName).containsExactly("email", "notes");
		DatasetColumn email = reloaded.getColumns().getFirst();
		assertThat(email.getInferredType()).isEqualTo(InferredType.STRING);
		assertThat(email.getSampleValues()).containsExactly("ana@example.com", "with,comma \"and quotes\"");
		assertThat(email.getRecommendation()).isEqualTo(new Recommendation(Classification.CONTACT,
				new BigDecimal("0.90"), List.of("Column name contains 'email'")));
		assertThat(email.getReviewStatus()).isEqualTo(ReviewStatus.PENDING);
		assertThat(email.getFinalClassification()).isNull();
	}

	@Test
	void replacesTheTagsOnAColumn() {
		Tag gdpr = tags.save(new Tag("gdpr", TagColor.BLUE));
		Tag legacy = tags.save(new Tag("legacy", TagColor.GRAY));
		Tag verified = tags.save(new Tag("verified", TagColor.GREEN));
		Dataset dataset = datasets.save(customers());
		dataset.getColumns().getFirst().replaceTags(List.of(gdpr, legacy));
		flushAndClear();

		DatasetColumn column = datasets.findById(dataset.getId()).orElseThrow().getColumns().getFirst();
		column.replaceTags(List.of(tags.getReferenceById(gdpr.getId()), tags.getReferenceById(verified.getId())));
		flushAndClear();

		DatasetColumn reloaded = datasets.findById(dataset.getId()).orElseThrow().getColumns().getFirst();
		assertThat(reloaded.getTags()).extracting(Tag::getName).containsExactlyInAnyOrder("gdpr", "verified");
	}

	@Test
	void deletingADatasetRemovesItsColumnsButKeepsTheTags() {
		Tag gdpr = tags.save(new Tag("gdpr", TagColor.BLUE));
		Dataset dataset = datasets.save(customers());
		dataset.getColumns().getFirst().replaceTags(List.of(gdpr));
		flushAndClear();

		datasets.deleteById(dataset.getId());
		flushAndClear();

		assertThat(entityManager.createQuery("select count(c) from DatasetColumn c", Long.class).getSingleResult())
			.isZero();
		assertThat(tags.existsById(gdpr.getId())).isTrue();
	}

	private static Dataset customers() {
		Dataset dataset = new Dataset("Customers", null, "customers.csv", 2048, 120);
		dataset.addColumn(new DatasetColumn("email", InferredType.STRING, 3,
				List.of("ana@example.com", "with,comma \"and quotes\""), new Recommendation(Classification.CONTACT,
						new BigDecimal("0.90"), List.of("Column name contains 'email'"))));
		dataset.addColumn(new DatasetColumn("notes", InferredType.UNKNOWN, 120, List.of(),
				new Recommendation(Classification.GENERAL, null, List.of())));
		return dataset;
	}

	private void flushAndClear() {
		entityManager.flush();
		entityManager.clear();
	}

}
