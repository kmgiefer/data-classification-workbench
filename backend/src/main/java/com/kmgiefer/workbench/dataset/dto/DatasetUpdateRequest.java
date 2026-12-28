package com.kmgiefer.workbench.dataset.dto;

import com.kmgiefer.workbench.common.NoNullCharacters;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Changes only the fields that are present.
 *
 * @param description blank removes the description
 */
public record DatasetUpdateRequest(
		@Size(max = 150) @NoNullCharacters @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") String name,
		@Size(max = 1000) @NoNullCharacters String description) {

	public DatasetUpdateRequest {
		name = name == null ? null : name.strip();
		description = description == null ? null : description.strip();
	}

}
