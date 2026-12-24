package com.kmgiefer.workbench.classification;

import java.util.regex.Pattern;

/** Recognizes value formats that are distinctive enough to classify a column by themselves. */
final class ValueFormats {

	private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@.]{2,}");

	// Needs a plus sign or US punctuation, because plain digits could be any identifier.
	private static final Pattern PHONE = Pattern
		.compile("\\+\\d{8,15}|(?:\\+?1[-. ])?(?:\\(\\d{3}\\) ?|\\d{3}[-. ])\\d{3}[-. ]\\d{4}");

	// Area numbers 000, 666 and 900-999 are never issued.
	private static final Pattern SSN = Pattern.compile("(?!000|666|9)\\d{3}-(?!00)\\d{2}-(?!0000)\\d{4}");

	// The major card networks use numbers that start with 2 to 6.
	private static final Pattern CARD_DIGITS = Pattern.compile("[2-6]\\d{12,18}");

	private ValueFormats() {
	}

	static boolean isEmail(String value) {
		return EMAIL.matcher(value).matches();
	}

	static boolean isPhone(String value) {
		return PHONE.matcher(value).matches();
	}

	static boolean isSsn(String value) {
		return SSN.matcher(value).matches();
	}

	static boolean isCardNumber(String value) {
		String digits = value.replaceAll("[ -]", "");
		return CARD_DIGITS.matcher(digits).matches() && passesLuhnCheck(digits);
	}

	/** The checksum built into card numbers. About one random number in ten passes by chance. */
	private static boolean passesLuhnCheck(String digits) {
		int sum = 0;
		boolean doubled = false;
		for (int i = digits.length() - 1; i >= 0; i--) {
			int digit = digits.charAt(i) - '0';
			if (doubled) {
				digit *= 2;
				if (digit > 9) {
					digit -= 9;
				}
			}
			sum += digit;
			doubled = !doubled;
		}
		return sum % 10 == 0;
	}

}
