package com.kmgiefer.workbench.ingestion;

import java.util.List;

/**
 * What was learned about one column.
 *
 * @param nullCount number of missing values
 * @param sampleValues a few distinct values, safe to store and display
 * @param evidence a larger set of values for classification; keep in memory only, never store
 */
public record ColumnProfile(String name, InferredType inferredType, int nullCount, List<String> sampleValues,
		List<String> evidence) {

	public ColumnProfile {
		sampleValues = List.copyOf(sampleValues);
		evidence = List.copyOf(evidence);
	}

	/** Leaves out the values, which may be personal data and must not reach a log. */
	@Override
	public String toString() {
		return "ColumnProfile[name=%s, inferredType=%s, nullCount=%d]".formatted(name, inferredType, nullCount);
	}

}
