package com.kmgiefer.workbench.common;

/** The request is valid but clashes with something already stored. */
public class ConflictException extends RuntimeException {

	public ConflictException(String message) {
		super(message);
	}

}
