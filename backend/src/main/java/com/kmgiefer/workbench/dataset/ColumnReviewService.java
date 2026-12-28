package com.kmgiefer.workbench.dataset;

import com.kmgiefer.workbench.common.NotFoundException;
import com.kmgiefer.workbench.dataset.dto.ColumnResponse;
import com.kmgiefer.workbench.dataset.dto.ReviewRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ColumnReviewService {

	private final DatasetColumnRepository columns;

	ColumnReviewService(DatasetColumnRepository columns) {
		this.columns = columns;
	}

	/** Records a decision, replacing any earlier one. */
	@Transactional
	public ColumnResponse review(long columnId, ReviewRequest request) {
		request.requireConsistent();
		DatasetColumn column = columns.findById(columnId)
			.orElseThrow(() -> new NotFoundException("Column", columnId));
		switch (request.decision()) {
			case ACCEPT -> column.accept();
			case REJECT -> column.reject();
			case MODIFY -> column.classifyAs(request.classification());
		}
		return ColumnResponse.from(column);
	}

}
