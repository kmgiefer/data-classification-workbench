package com.kmgiefer.workbench.classification;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Recommends a classification from a column's name and values. The same input always gives the
 * same answer, and every answer comes with its reasons.
 */
public class ClassificationEngine {

	/** From most to least sensitive. When scores tie, the earlier one wins. */
	private static final List<Classification> TIE_ORDER = List.of(Classification.FINANCIAL, Classification.PERSONAL,
			Classification.CONTACT, Classification.GEOGRAPHIC, Classification.ORGANIZATIONAL);

	private static final BigDecimal THRESHOLD = new BigDecimal("0.50");

	/** Splits at punctuation, at camelCase humps (including "ZIPCode") and between letters and digits. */
	private static final Pattern WORD_BOUNDARY = Pattern.compile("[^\\p{L}\\p{N}]+|(?<=\\p{Ll})(?=\\p{Lu})"
			+ "|(?<=\\p{Lu})(?=\\p{Lu}\\p{Ll})|(?<=\\p{L})(?=\\p{N})|(?<=\\p{N})(?=\\p{L})");

	private final List<NameRule> nameRules;

	private final List<ValueRule> valueRules;

	ClassificationEngine(List<NameRule> nameRules, List<ValueRule> valueRules) {
		this.nameRules = List.copyOf(nameRules);
		this.valueRules = List.copyOf(valueRules);
	}

	public static ClassificationEngine withDefaultRules() {
		return new ClassificationEngine(DefaultRules.nameRules(), DefaultRules.valueRules());
	}

	public Recommendation classify(ColumnEvidence column) {
		if (column.yesNo()) {
			// A column such as email_verified describes an email address but does not contain one.
			return general("Contains only yes/no or true/false values");
		}
		List<NameRule> nameMatches = mostSpecificNameMatches(column.name());
		List<ValueRule> valueMatches = valueRules.stream().filter(rule -> rule.matches(column.values())).toList();

		Recommendation best = null;
		for (Classification classification : TIE_ORDER) {
			Recommendation candidate = score(classification, nameMatches, valueMatches, column.values());
			if (best == null || candidate.score().compareTo(best.score()) > 0) {
				best = candidate;
			}
		}
		return best.score().compareTo(THRESHOLD) >= 0 ? best : general("No rule matched strongly enough");
	}

	/** Keeps only the longest matches, so that "cost center" is not also read as "cost". */
	private List<NameRule> mostSpecificNameMatches(String name) {
		List<String> words = splitIntoWords(name);
		List<NameRule> matches = nameRules.stream().filter(rule -> rule.matches(words)).toList();
		int longest = matches.stream().mapToInt(NameRule::wordCount).max().orElse(0);
		return matches.stream().filter(rule -> rule.wordCount() == longest).toList();
	}

	private static List<String> splitIntoWords(String name) {
		return Arrays.stream(WORD_BOUNDARY.split(name))
			.filter(word -> !word.isEmpty())
			.map(word -> word.toLowerCase(Locale.ROOT))
			.toList();
	}

	/**
	 * Combines the strongest name rule n and value rule v as 1 - (1 - n)(1 - v): agreement raises
	 * the score, and a missing signal counts as 0.
	 */
	private static Recommendation score(Classification classification, List<NameRule> nameMatches,
			List<ValueRule> valueMatches, List<String> values) {
		Optional<NameRule> name = nameMatches.stream()
			.filter(rule -> rule.classification() == classification)
			.max(Comparator.comparing(NameRule::score));
		Optional<ValueRule> value = valueMatches.stream()
			.filter(rule -> rule.classification() == classification)
			.max(Comparator.comparing(ValueRule::score));

		BigDecimal doubt = BigDecimal.ONE.subtract(name.map(NameRule::score).orElse(BigDecimal.ZERO))
			.multiply(BigDecimal.ONE.subtract(value.map(ValueRule::score).orElse(BigDecimal.ZERO)));
		List<String> reasons = new ArrayList<>();
		name.map(NameRule::reason).ifPresent(reasons::add);
		value.map(rule -> rule.reason(values)).ifPresent(reasons::add);
		// Rounding down means strong evidence shows as 0.99, never as a certain 1.00.
		return new Recommendation(classification, BigDecimal.ONE.subtract(doubt).setScale(2, RoundingMode.DOWN),
				reasons);
	}

	private static Recommendation general(String reason) {
		return new Recommendation(Classification.GENERAL, null, List.of(reason));
	}

}
