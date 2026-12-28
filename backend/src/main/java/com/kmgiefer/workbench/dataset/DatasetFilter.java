package com.kmgiefer.workbench.dataset;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.kmgiefer.workbench.classification.Classification;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

/**
 * Catalog filters. A dataset must satisfy every one that is set. Classification and tag may match
 * different columns.
 *
 * @param text part of the dataset's name, its description or a column name, ignoring case
 */
record DatasetFilter(String text, Classification classification, Long tagId) {

	Specification<Dataset> toSpecification() {
		return (dataset, query, criteria) -> {
			HibernateCriteriaBuilder builder = (HibernateCriteriaBuilder) criteria;
			List<Predicate> conditions = new ArrayList<>();
			if (StringUtils.hasText(text)) {
				String pattern = "%" + escapeWildcards(text.strip()) + "%";
				conditions.add(builder.or(builder.ilike(dataset.get("name"), pattern, '\\'),
						builder.ilike(dataset.get("description"), pattern, '\\'),
						hasColumn(dataset, query, builder,
								column -> builder.ilike(column.get("name"), pattern, '\\'))));
			}
			if (classification != null) {
				conditions.add(hasColumn(dataset, query, builder, column -> isClassifiedAs(column, builder)));
			}
			if (tagId != null) {
				conditions.add(hasColumn(dataset, query, builder,
						column -> builder.equal(column.join("tags").get("id"), tagId)));
			}
			return builder.and(conditions.toArray(Predicate[]::new));
		};
	}

	/** Must match {@link DatasetColumn#getEffectiveClassification()}. */
	private Predicate isClassifiedAs(Root<DatasetColumn> column, CriteriaBuilder builder) {
		return builder.or(builder.equal(column.get("finalClassification"), classification),
				builder.and(builder.equal(column.get("reviewStatus"), ReviewStatus.PENDING),
						builder.equal(column.get("recommendedClassification"), classification)));
	}

	/** Uses EXISTS, not a join, so a dataset with several matching columns is found only once. */
	private static Predicate hasColumn(Root<Dataset> dataset, CriteriaQuery<?> query, CriteriaBuilder builder,
			Function<Root<DatasetColumn>, Predicate> condition) {
		Subquery<Integer> matches = query.subquery(Integer.class);
		Root<DatasetColumn> column = matches.from(DatasetColumn.class);
		matches.select(builder.literal(1))
			.where(builder.equal(column.get("dataset"), dataset), condition.apply(column));
		return builder.exists(matches);
	}

	/** So that searching for "100%" or "order_id" finds exactly that text. */
	private static String escapeWildcards(String text) {
		return text.replaceAll("[\\\\%_]", "\\\\$0");
	}

}
