package com.kmgiefer.workbench.common;

/** The request comes from somewhere the app does not trust. */
class ForbiddenException extends RuntimeException {

	ForbiddenException(String message) {
		super(message);
	}

}
