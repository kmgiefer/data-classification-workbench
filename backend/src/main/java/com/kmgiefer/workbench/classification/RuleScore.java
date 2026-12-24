package com.kmgiefer.workbench.classification;

import java.math.BigDecimal;

final class RuleScore {

	private RuleScore() {
	}

	/** A single rule is never worthless and never certain. */
	static BigDecimal requireValid(BigDecimal score) {
		if (score.signum() <= 0 || score.compareTo(BigDecimal.ONE) >= 0) {
			throw new IllegalArgumentException("A rule score must be between 0 and 1, exclusive: " + score);
		}
		return score;
	}

}
