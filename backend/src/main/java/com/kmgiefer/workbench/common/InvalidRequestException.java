package com.kmgiefer.workbench.common;

/** A request field is wrong in a way that annotations cannot express. */
public class InvalidRequestException extends RuntimeException {

	private final String field;

	public InvalidRequestException(String field, String message) {
		super(message);
		this.field = field;
	}

	public String field() {
		return field;
	}

}
