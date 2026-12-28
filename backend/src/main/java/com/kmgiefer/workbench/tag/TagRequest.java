package com.kmgiefer.workbench.tag;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TagRequest(
		@NotBlank @Size(max = 50) @Pattern(regexp = "[^\\x00]*",
				message = "must not contain null characters") String name,
		@NotNull TagColor color) {

	public TagRequest {
		name = name == null ? null : name.strip();
	}

}
