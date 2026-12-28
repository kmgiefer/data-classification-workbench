package com.kmgiefer.workbench.dataset.dto;

import java.time.Instant;
import java.util.List;

import com.kmgiefer.workbench.classification.Classification;

/** One row of the catalog. Classifications are the distinct effective ones across all columns. */
public record DatasetSummaryResponse(long id, String name, int rowCount, long columnCount, long pendingReviewCount,
		List<Classification> classifications, Instant createdAt) {

}
