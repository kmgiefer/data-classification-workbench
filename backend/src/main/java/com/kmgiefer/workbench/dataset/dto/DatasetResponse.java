package com.kmgiefer.workbench.dataset.dto;

import java.time.Instant;
import java.util.List;

import com.kmgiefer.workbench.dataset.Dataset;

public record DatasetResponse(long id, String name, String description, String originalFilename, long fileSizeBytes,
		int rowCount, Instant createdAt, Instant updatedAt, List<ColumnResponse> columns) {

	public static DatasetResponse from(Dataset dataset) {
		return new DatasetResponse(dataset.getId(), dataset.getName(), dataset.getDescription(),
				dataset.getOriginalFilename(), dataset.getFileSizeBytes(), dataset.getRowCount(),
				dataset.getCreatedAt(), dataset.getUpdatedAt(),
				dataset.getColumns().stream().map(ColumnResponse::from).toList());
	}

}
