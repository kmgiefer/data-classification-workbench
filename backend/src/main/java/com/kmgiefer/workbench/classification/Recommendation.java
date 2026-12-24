package com.kmgiefer.workbench.classification;

import java.math.BigDecimal;
import java.util.List;

/**
 * What the rules suggest for one column, and why.
 *
 * @param score rule strength from 0 to 1, not a probability; null when no rule matched
 */
public record Recommendation(Classification classification, BigDecimal score, List<String> reasons) {

	public Recommendation {
		reasons = List.copyOf(reasons);
	}

}
