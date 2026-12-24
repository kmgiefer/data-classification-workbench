package com.kmgiefer.workbench.ingestion;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TypeInferrerTest {

	@ParameterizedTest(name = "{0} is {1}")
	@CsvSource(delimiter = '|', textBlock = """
			0                         | INTEGER
			-42                       | INTEGER
			4111111111111111          | INTEGER
			123456789012345678901234  | INTEGER
			3.14                      | DECIMAL
			-0.5                      | DECIMAL
			.5                        | DECIMAL
			true                      | BOOLEAN
			FALSE                     | BOOLEAN
			Yes                       | BOOLEAN
			2024-02-29                | DATE
			2/29/2024                 | DATE
			12/31/2024                | DATE
			2024-01-31T10:15:30       | TIMESTAMP
			2024-01-31 10:15:30       | TIMESTAMP
			2024-01-31T10:15:30.123Z  | TIMESTAMP
			2024-01-31T10:15:30+02:00 | TIMESTAMP
			hello                     | STRING
			""")
	void infersTheTypeOfASingleValue(String value, InferredType expected) {
		assertThat(infer(value)).isEqualTo(expected);
	}

	@ParameterizedTest(name = "{0} stays text: {1}")
	@CsvSource(delimiter = '|', textBlock = """
			02134        | a leading zero would be lost
			00.5         | a leading zero would be lost
			+15551234567 | a phone number, not a quantity
			1,234.50     | thousands separators are not supported
			$12.00       | currency symbols are not supported
			1.           | not a complete number
			-            | not a number
			2023-02-29   | not a real date
			13/01/2024   | not a real US date
			2024-1-5     | not ISO format
			2024-01-31 25:00 | not a real time
			""")
	void keepsAmbiguousOrInvalidValuesAsText(String value, String reason) {
		assertThat(infer(value)).as(reason).isEqualTo(InferredType.STRING);
	}

	@ParameterizedTest(name = "{0} + {1} is {2}")
	@CsvSource({ "1, 2.5, DECIMAL", "2.5, 1, DECIMAL", "1, true, STRING", "2024-01-31, 1/31/2024, DATE",
			"2024-01-31, 2024-01-31T10:15:30, TIMESTAMP", "2024-01-31, 5, STRING", "1, x, STRING" })
	void choosesTheNarrowestTypeThatFitsEveryValue(String first, String second, InferredType expected) {
		assertThat(infer(first, second)).isEqualTo(expected);
	}

	@Test
	void oneOddValueAnywhereMakesTheColumnText() {
		TypeInferrer inferrer = new TypeInferrer();
		for (int i = 0; i < 5000; i++) {
			inferrer.accept(Integer.toString(i));
		}
		inferrer.accept("oops");

		assertThat(inferrer.result()).isEqualTo(InferredType.STRING);
	}

	@Test
	void isUnknownWithoutValues() {
		assertThat(infer()).isEqualTo(InferredType.UNKNOWN);
	}

	private static InferredType infer(String... values) {
		TypeInferrer inferrer = new TypeInferrer();
		for (String value : values) {
			inferrer.accept(value);
		}
		return inferrer.result();
	}

}
