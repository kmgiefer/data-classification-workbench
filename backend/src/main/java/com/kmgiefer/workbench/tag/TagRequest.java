package com.kmgiefer.workbench.tag;

import com.kmgiefer.workbench.common.NoNullCharacters;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TagRequest(@NotBlank @Size(max = 50) @NoNullCharacters String name, @NotNull TagColor color) {

	public TagRequest {
		name = name == null ? null : name.strip();
	}

}
