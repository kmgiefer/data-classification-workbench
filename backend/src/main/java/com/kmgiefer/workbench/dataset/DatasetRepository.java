package com.kmgiefer.workbench.dataset;

import java.util.Collection;
import java.util.List;

import com.kmgiefer.workbench.classification.Classification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface DatasetRepository extends JpaRepository<Dataset, Long>, JpaSpecificationExecutor<Dataset> {

	/**
	 * Counts columns by dataset and effective classification. The CASE must match
	 * {@link DatasetColumn#getEffectiveClassification()}.
	 */
	@Query("""
			select new com.kmgiefer.workbench.dataset.DatasetRepository$ColumnCount(
			    c.dataset.id,
			    case when c.reviewStatus = PENDING then c.recommendedClassification else c.finalClassification end,
			    count(c),
			    sum(case when c.reviewStatus = PENDING then 1L else 0L end))
			from DatasetColumn c
			where c.dataset.id in :datasetIds
			group by c.dataset.id,
			    case when c.reviewStatus = PENDING then c.recommendedClassification else c.finalClassification end
			""")
	List<ColumnCount> countColumns(Collection<Long> datasetIds);

	/** Deletes with one statement and lets the database cascade. Returns how many datasets were removed. */
	@Modifying
	@Query("delete from Dataset d where d.id = :id")
	int deleteDataset(long id);

	/** @param classification null for columns whose recommendation was rejected */
	record ColumnCount(Long datasetId, Classification classification, Long columns, Long pending) {

	}

}
