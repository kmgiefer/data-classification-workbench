package com.kmgiefer.workbench.dataset;

import com.kmgiefer.workbench.dataset.dto.ColumnResponse;
import com.kmgiefer.workbench.dataset.dto.ReviewRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/columns")
class ColumnController {

	private final ColumnReviewService reviews;

	ColumnController(ColumnReviewService reviews) {
		this.reviews = reviews;
	}

	@PutMapping("/{id}/review")
	ColumnResponse review(@PathVariable long id, @Valid @RequestBody ReviewRequest request) {
		return reviews.review(id, request);
	}

}
