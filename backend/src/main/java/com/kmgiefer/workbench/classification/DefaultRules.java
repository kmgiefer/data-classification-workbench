package com.kmgiefer.workbench.classification;

import static com.kmgiefer.workbench.classification.Classification.CONTACT;
import static com.kmgiefer.workbench.classification.Classification.FINANCIAL;
import static com.kmgiefer.workbench.classification.Classification.GEOGRAPHIC;
import static com.kmgiefer.workbench.classification.Classification.ORGANIZATIONAL;
import static com.kmgiefer.workbench.classification.Classification.PERSONAL;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/** The built-in rules. To add one, add an entry here and a case to ClassificationEngineTest. */
final class DefaultRules {

	/** The phrase has essentially one meaning. */
	private static final BigDecimal STRONG = new BigDecimal("0.90");

	/** The phrase usually means this, with known exceptions. */
	private static final BigDecimal MEDIUM = new BigDecimal("0.75");

	/** The phrase is ambiguous, but this is the likeliest meaning. */
	private static final BigDecimal WEAK = new BigDecimal("0.60");

	private DefaultRules() {
	}

	static List<NameRule> nameRules() {
		return Stream.of(
				phrases(PERSONAL, STRONG, "first name", "firstname", "last name", "lastname", "middle name",
						"middle initial", "full name", "fullname", "given name", "family name", "surname", "maiden name",
						"date of birth", "birth date", "birth year", "birthdate", "birthday", "dob", "ssn", "social security",
						"passport", "driver license", "drivers license"),
				phrases(PERSONAL, MEDIUM, "customer name", "employee name", "patient name", "contact name", "gender", "sex",
						"nationality", "marital status"),
				phrases(PERSONAL, WEAK, "user name", "username", "age", "race", "ip address"),

				phrases(CONTACT, STRONG, "email", "e mail", "email address", "phone", "telephone", "phone number", "mobile number",
						"street address", "mailing address", "home address", "billing address", "shipping address"),
				phrases(CONTACT, MEDIUM, "fax", "street"),
				phrases(CONTACT, WEAK, "address", "addr", "mobile"),

				phrases(FINANCIAL, STRONG, "salary", "iban", "account number", "bank account", "routing number",
						"card number", "credit card", "cvv", "tax id"),
				phrases(FINANCIAL, MEDIUM, "income", "wage", "revenue", "balance", "credit limit", "credit score", "payment"),
				phrases(FINANCIAL, WEAK, "price", "cost", "amount", "currency", "invoice"),

				phrases(GEOGRAPHIC, STRONG, "postal code", "postcode", "zip code", "zipcode", "latitude", "longitude"),
				phrases(GEOGRAPHIC, MEDIUM, "city", "country", "county", "province", "zip", "lat", "lng", "lon"),
				phrases(GEOGRAPHIC, WEAK, "state", "region", "location"),

				phrases(ORGANIZATIONAL, STRONG, "company name", "department", "employer", "job title",
						"business unit", "cost center"),
				phrases(ORGANIZATIONAL, MEDIUM, "company", "organization", "org", "dept", "division"),
				phrases(ORGANIZATIONAL, WEAK, "vendor", "supplier", "team", "manager"))
			.flatMap(rules -> rules)
			.toList();
	}

	static List<ValueRule> valueRules() {
		return List.of(new ValueRule("email addresses", CONTACT, STRONG, ValueFormats::isEmail),
				new ValueRule("phone numbers", CONTACT, MEDIUM, ValueFormats::isPhone),
				new ValueRule("US Social Security numbers", PERSONAL, STRONG, ValueFormats::isSsn),
				new ValueRule("payment card numbers", FINANCIAL, STRONG, ValueFormats::isCardNumber));
	}

	private static Stream<NameRule> phrases(Classification classification, BigDecimal score, String... phrases) {
		return Arrays.stream(phrases).map(phrase -> new NameRule(phrase, classification, score));
	}

}
