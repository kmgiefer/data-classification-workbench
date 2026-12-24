package com.kmgiefer.workbench.ingestion;

import java.time.DateTimeException;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Infers one column's type in a single pass. Every type starts as a candidate, and each value
 * removes the candidates it does not fit. The narrowest one left is the answer.
 */
class TypeInferrer {

	// Leading zeros and plus signs are excluded so that ZIP codes and phone numbers stay text.
	private static final Pattern INTEGER = Pattern.compile("-?(?:0|[1-9]\\d*)");

	private static final Pattern DECIMAL = Pattern.compile("-?(?:(?:0|[1-9]\\d*)(?:\\.\\d+)?|\\.\\d+)");

	private static final Set<String> BOOLEANS = Set.of("true", "false", "yes", "no");

	private static final DateTimeFormatter US_DATE = DateTimeFormatter.ofPattern("M/d/uuuu")
		.withResolverStyle(ResolverStyle.STRICT);

	private final EnumSet<InferredType> candidates = EnumSet.complementOf(EnumSet.of(InferredType.UNKNOWN));

	private boolean hasValues;

	void accept(String value) {
		hasValues = true;
		candidates.removeIf(type -> !fits(value, type));
	}

	InferredType result() {
		// An EnumSet iterates in declaration order, so the first candidate is the narrowest.
		return hasValues ? candidates.iterator().next() : InferredType.UNKNOWN;
	}

	private static boolean fits(String value, InferredType type) {
		return switch (type) {
			case INTEGER -> INTEGER.matcher(value).matches();
			case DECIMAL -> DECIMAL.matcher(value).matches();
			case BOOLEAN -> BOOLEANS.contains(value.toLowerCase(Locale.ROOT));
			case DATE -> isDate(value);
			case TIMESTAMP -> isDate(value) || isTimestamp(value);
			case STRING -> true;
			case UNKNOWN -> false;
		};
	}

	private static boolean isDate(String value) {
		return parses(DateTimeFormatter.ISO_LOCAL_DATE, value) || parses(US_DATE, value);
	}

	private static boolean isTimestamp(String value) {
		return parses(DateTimeFormatter.ISO_DATE_TIME, value.replaceFirst(" ", "T"));
	}

	private static boolean parses(DateTimeFormatter format, String value) {
		try {
			format.parse(value);
			return true;
		}
		catch (DateTimeException ex) {
			return false;
		}
	}

}
