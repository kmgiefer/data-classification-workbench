package com.kmgiefer.workbench.common;

import java.util.List;

import org.springframework.data.domain.Page;

public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

	/** Takes paging details from {@code page} and the content from {@code items}. */
	public static <T> PageResponse<T> of(Page<?> page, List<T> items) {
		return new PageResponse<>(items, page.getNumber(), page.getSize(), page.getTotalElements(),
				page.getTotalPages());
	}

}
