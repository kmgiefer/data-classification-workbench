package com.kmgiefer.workbench;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Exceptions are logged, so they must not carry the data that caused them. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ErrorPrivacyTest {

	@Autowired
	private JdbcClient jdbc;

	@Test
	void databaseErrorsDoNotQuoteTheRejectedRow() {
		Throwable error = catchThrowable(() -> jdbc.sql("INSERT INTO tag (name, color) VALUES (?, 'NOT_A_COLOR')")
			.param("private value")
			.update());

		assertThat(error).hasStackTraceContaining("violates check constraint");
		assertThat(error.toString() + error.getCause()).doesNotContain("private value");
	}

}
