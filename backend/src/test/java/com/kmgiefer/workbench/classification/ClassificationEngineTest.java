package com.kmgiefer.workbench.classification;

import static com.kmgiefer.workbench.classification.Classification.CONTACT;
import static com.kmgiefer.workbench.classification.Classification.FINANCIAL;
import static com.kmgiefer.workbench.classification.Classification.GENERAL;
import static com.kmgiefer.workbench.classification.Classification.GEOGRAPHIC;
import static com.kmgiefer.workbench.classification.Classification.ORGANIZATIONAL;
import static com.kmgiefer.workbench.classification.Classification.PERSONAL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class ClassificationEngineTest {

	private final ClassificationEngine engine = ClassificationEngine.withDefaultRules();

	@Nested
	class ColumnNames {

		@ParameterizedTest
		@CsvSource({ "first_name, PERSONAL", "date_of_birth, PERSONAL", "ssn, PERSONAL", "email, CONTACT",
				"mobile_phone, CONTACT", "street_address, CONTACT", "salary, FINANCIAL", "account_number, FINANCIAL",
				"iban, FINANCIAL", "city, GEOGRAPHIC", "postal_code, GEOGRAPHIC", "latitude, GEOGRAPHIC",
				"department, ORGANIZATIONAL", "job_title, ORGANIZATIONAL", "quantity, GENERAL",
				"middle_initial, PERSONAL", "birth_year, PERSONAL", "sex, PERSONAL", "race, PERSONAL",
				"addr2, CONTACT", "credit_score, FINANCIAL", "org_name, ORGANIZATIONAL" })
		void recognizesCommonNames(String name, Classification expected) {
			assertThat(classify(name)).isEqualTo(expected);
		}

		@ParameterizedTest
		@ValueSource(strings = { "cust_email", "custEmail", "CUSTOMER EMAIL", "customer-email", "Email1", "e-mail",
				"customerEMAILAddress" })
		void understandsNamingStyles(String name) {
			assertThat(classify(name)).isEqualTo(CONTACT);
		}

		@ParameterizedTest
		@ValueSource(strings = { "description", "capacity", "percentage", "page", "estate", "classname" })
		void doesNotMatchPartsOfWords(String name) {
			assertThat(classify(name)).isEqualTo(GENERAL);
		}

		@ParameterizedTest
		@CsvSource({ "customer_name, PERSONAL", "company_name, ORGANIZATIONAL", "vendor_name, ORGANIZATIONAL",
				"product_name, GENERAL", "name, GENERAL", "cost, FINANCIAL", "cost_center, ORGANIZATIONAL",
				"address, CONTACT", "ip_address, PERSONAL", "company_email, CONTACT", "billing_zip, GEOGRAPHIC" })
		void usesTheMostSpecificMeaning(String name, Classification expected) {
			assertThat(classify(name)).isEqualTo(expected);
		}

		@ParameterizedTest
		@MethodSource("com.kmgiefer.workbench.classification.DefaultRules#nameRules")
		void everyConvincingDefaultRuleCanWin(NameRule rule) {
			Classification expected = rule.score().compareTo(new BigDecimal("0.5")) >= 0 ? rule.classification()
					: GENERAL;

			assertThat(classify(rule.phrase())).isEqualTo(expected);
		}

	}

	@Nested
	class ColumnValues {

		@ParameterizedTest
		@CsvSource(delimiter = '|', textBlock = """
				ana@example.com     | CONTACT
				+15551234567        | CONTACT
				(555) 123-4567      | CONTACT
				555-123-4567        | CONTACT
				+1 555.123.4567     | CONTACT
				123-45-6789         | PERSONAL
				4111 1111 1111 1111 | FINANCIAL
				378282246310005     | FINANCIAL
				""")
		void recognizesFormatsWhateverTheName(String value, Classification expected) {
			assertThat(classify("field_7", value)).isEqualTo(expected);
		}

		@ParameterizedTest
		@CsvSource(delimiter = '|', textBlock = """
				5551234567          | ten digits could be any identifier
				000-12-3456         | never issued as an SSN
				4111 1111 1111 1112 | fails the card checksum
				0000000000000000    | passes the checksum but is not a card
				ana@example         | no domain ending
				02134               | five digits could be any code
				""")
		void ignoresLookalikes(String value, String reason) {
			assertThat(classify("field_7", value)).as(reason).isEqualTo(GENERAL);
		}

		@ParameterizedTest
		@CsvSource({ "80, CONTACT", "79, GENERAL" })
		void needsFourInFiveValuesToMatch(int matching, Classification expected) {
			List<String> values = new ArrayList<>(Collections.nCopies(matching, "ana@example.com"));
			values.addAll(Collections.nCopies(100 - matching, "unknown"));

			assertThat(engine.classify(new ColumnEvidence("field_7", false, values)).classification())
				.isEqualTo(expected);
		}

		@Test
		void handlesHugeValuesQuickly() {
			String hostile = "a@" + ".".repeat(1_000_000) + " x";

			Assertions.assertTimeoutPreemptively(Duration.ofSeconds(2), () -> classify("field_7", hostile));
		}

	}

	@Nested
	class Recommendations {

		@Test
		void combinesAgreeingEvidenceAndExplainsIt() {
			Recommendation result = recommend("email_address", "ana@example.com", "raj@example.com");

			assertThat(result).isEqualTo(new Recommendation(CONTACT, new BigDecimal("0.99"),
					List.of("Column name contains 'email address'", "100% of checked values look like email addresses")));
		}

		@Test
		void letsStrongValuesOverruleAWeakName() {
			Recommendation result = recommend("location", "ana@example.com");

			assertThat(result.classification()).isEqualTo(CONTACT);
			assertThat(result.reasons()).containsExactly("100% of checked values look like email addresses");
		}

		@Test
		void fallsBackToGeneralWithoutAScore() {
			assertThat(recommend("quantity", "7"))
				.isEqualTo(new Recommendation(GENERAL, null, List.of("No rule matched strongly enough")));
		}

		@Test
		void treatsYesNoColumnsAsGeneral() {
			Recommendation result = engine.classify(new ColumnEvidence("email_verified", true, List.of("yes", "no")));

			assertThat(result)
				.isEqualTo(new Recommendation(GENERAL, null, List.of("Contains only yes/no or true/false values")));
		}

		@Test
		void breaksTiesInAFixedOrder() {
			List<NameRule> rules = List.of(rule(ORGANIZATIONAL), rule(GEOGRAPHIC), rule(CONTACT), rule(PERSONAL),
					rule(FINANCIAL));

			for (Classification expected : List.of(FINANCIAL, PERSONAL, CONTACT, GEOGRAPHIC, ORGANIZATIONAL)) {
				assertThat(new ClassificationEngine(rules, List.of())
					.classify(new ColumnEvidence("thing", false, List.of()))
					.classification()).isEqualTo(expected);
				rules = rules.stream().filter(rule -> rule.classification() != expected).toList();
			}
		}

		@ParameterizedTest
		@CsvSource({ "0.50, PERSONAL", "0.49, GENERAL" })
		void needsAScoreOfAtLeastOneHalf(String score, Classification expected) {
			ClassificationEngine custom = new ClassificationEngine(
					List.of(new NameRule("thing", PERSONAL, new BigDecimal(score))), List.of());

			assertThat(custom.classify(new ColumnEvidence("thing", false, List.of())).classification())
				.isEqualTo(expected);
		}

		@Test
		void neverClaimsCertainty() {
			assertThat(recommend("ssn", "123-45-6789").score()).isLessThan(BigDecimal.ONE);
		}

		@ParameterizedTest
		@ValueSource(strings = { "0", "1", "1.5" })
		void rejectsRulesWithImpossibleScores(String score) {
			assertThatIllegalArgumentException()
				.isThrownBy(() -> new NameRule("thing", PERSONAL, new BigDecimal(score)));
		}

		private static NameRule rule(Classification classification) {
			return new NameRule("thing", classification, new BigDecimal("0.7"));
		}

	}

	@Test
	void doesNotRevealValuesWhenPrinted() {
		assertThat(new ColumnEvidence("email", false, List.of("ana@example.com")).toString()).contains("email")
			.doesNotContain("ana@");
	}

	private Recommendation recommend(String name, String... values) {
		return engine.classify(new ColumnEvidence(name, false, List.of(values)));
	}

	private Classification classify(String name, String... values) {
		return recommend(name, values).classification();
	}

}
