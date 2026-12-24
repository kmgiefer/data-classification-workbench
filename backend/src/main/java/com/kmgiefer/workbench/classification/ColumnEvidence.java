package com.kmgiefer.workbench.classification;

import java.util.List;

/**
 * What the engine knows about one column.
 *
 * @param yesNo whether the column holds only booleans
 * @param values non-missing values to check; may be a subset of the column
 */
public record ColumnEvidence(String name, boolean yesNo, List<String> values) {

	public ColumnEvidence {
		values = List.copyOf(values);
	}

	/** Leaves out the values, which may be personal data and must not reach a log. */
	@Override
	public String toString() {
		return "ColumnEvidence[name=%s, yesNo=%s, values=%d]".formatted(name, yesNo, values.size());
	}

}
