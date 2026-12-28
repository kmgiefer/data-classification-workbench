package com.kmgiefer.workbench.dataset.dto;

import java.util.Comparator;
import java.util.List;

import com.kmgiefer.workbench.classification.Classification;
import com.kmgiefer.workbench.classification.Recommendation;
import com.kmgiefer.workbench.dataset.DatasetColumn;
import com.kmgiefer.workbench.dataset.ReviewStatus;
import com.kmgiefer.workbench.ingestion.InferredType;
import com.kmgiefer.workbench.tag.TagResponse;

public record ColumnResponse(long id, int position, String name, InferredType inferredType, int nullCount,
		List<String> sampleValues, Recommendation recommendation, ReviewStatus reviewStatus,
		Classification finalClassification, Classification effectiveClassification, List<TagResponse> tags) {

	public static ColumnResponse from(DatasetColumn column) {
		List<TagResponse> tags = column.getTags()
			.stream()
			.map(TagResponse::from)
			.sorted(Comparator.comparing(TagResponse::name, String.CASE_INSENSITIVE_ORDER))
			.toList();
		return new ColumnResponse(column.getId(), column.getPosition(), column.getName(), column.getInferredType(),
				column.getNullCount(), column.getSampleValues(), column.getRecommendation(), column.getReviewStatus(),
				column.getFinalClassification(), column.getEffectiveClassification(), tags);
	}

}
