package com.kmgiefer.workbench.common;

public class NotFoundException extends RuntimeException {

	public NotFoundException(String resource, long id) {
		super("%s %d was not found.".formatted(resource, id));
	}

}
