package com.kmgiefer.workbench.ingestion;

import java.util.List;

public record CsvProfile(int rowCount, List<ColumnProfile> columns) {

	public CsvProfile {
		columns = List.copyOf(columns);
	}

}
