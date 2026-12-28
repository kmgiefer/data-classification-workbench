package com.kmgiefer.workbench.dataset;

import com.kmgiefer.workbench.common.NotFoundException;
import com.kmgiefer.workbench.dataset.dto.ColumnResponse;
import com.kmgiefer.workbench.dataset.dto.TagAssignmentRequest;
import com.kmgiefer.workbench.tag.TagService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ColumnTagService {

	private final DatasetColumnRepository columns;

	private final TagService tags;

	ColumnTagService(DatasetColumnRepository columns, TagService tags) {
		this.columns = columns;
		this.tags = tags;
	}

	/** Gives the column exactly the requested tags. */
	@Transactional
	public ColumnResponse replaceTags(long columnId, TagAssignmentRequest request) {
		DatasetColumn column = columns.findById(columnId)
			.orElseThrow(() -> new NotFoundException("Column", columnId));
		column.replaceTags(tags.getAll(request.tagIds()));
		return ColumnResponse.from(column);
	}

}
