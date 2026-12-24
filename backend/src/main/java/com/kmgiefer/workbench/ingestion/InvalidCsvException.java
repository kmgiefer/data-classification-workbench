package com.kmgiefer.workbench.ingestion;

import java.util.List;

/** The uploaded file cannot be used. The message and errors are written for the person who uploaded it. */
public class InvalidCsvException extends RuntimeException {

	private final List<CsvError> errors;

	InvalidCsvException(String message) {
		this(message, List.of());
	}

	InvalidCsvException(String message, List<CsvError> errors) {
		super(message);
		this.errors = List.copyOf(errors);
	}

	public List<CsvError> errors() {
		return errors;
	}

}
