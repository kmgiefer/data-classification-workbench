package com.kmgiefer.workbench.classification;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Predicate;

/**
 * Suggests a classification when at least 80% of a column's values have a known format.
 *
 * @param description plural noun used in the reason, such as "email addresses"
 */
record ValueRule(String description, Classification classification, BigDecimal score, Predicate<String> format) {

	private static final int REQUIRED_PERCENT = 80;

	/** Longer than any supported format, and short enough that no pattern can be slow. */
	private static final int MAX_VALUE_LENGTH = 254;

	ValueRule {
		RuleScore.requireValid(score);
	}

	boolean matches(List<String> values) {
		return !values.isEmpty() && matchingPercent(values) >= REQUIRED_PERCENT;
	}

	String reason(List<String> values) {
		return "%d%% of checked values look like %s".formatted(matchingPercent(values), description);
	}

	/** Rounded down, so 100% always means every value. */
	private int matchingPercent(List<String> values) {
		long matching = values.stream()
			.filter(value -> value.length() <= MAX_VALUE_LENGTH && format.test(value))
			.count();
		return (int) (matching * 100 / values.size());
	}

}
