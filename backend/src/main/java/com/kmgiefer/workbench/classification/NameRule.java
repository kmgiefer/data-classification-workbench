package com.kmgiefer.workbench.classification;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * Suggests a classification when a column name contains a phrase as whole words.
 *
 * @param phrase lower-case words separated by single spaces
 */
record NameRule(String phrase, Classification classification, BigDecimal score) {

	NameRule {
		RuleScore.requireValid(score);
	}

	boolean matches(List<String> nameWords) {
		return Collections.indexOfSubList(nameWords, words()) >= 0;
	}

	int wordCount() {
		return words().size();
	}

	String reason() {
		return "Column name contains '%s'".formatted(phrase);
	}

	private List<String> words() {
		return List.of(phrase.split(" "));
	}

}
