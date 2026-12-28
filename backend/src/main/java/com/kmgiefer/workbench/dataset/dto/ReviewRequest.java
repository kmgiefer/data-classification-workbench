package com.kmgiefer.workbench.dataset.dto;

import com.kmgiefer.workbench.classification.Classification;
import com.kmgiefer.workbench.common.InvalidRequestException;
import com.kmgiefer.workbench.dataset.ReviewDecision;
import jakarta.validation.constraints.NotNull;

/** @param classification the reviewer's choice; present exactly when the decision is MODIFY */
public record ReviewRequest(@NotNull ReviewDecision decision, Classification classification) {

	/** Annotations check single fields; this checks that the two agree. */
	public void requireConsistent() {
		if (decision == ReviewDecision.MODIFY && classification == null) {
			throw new InvalidRequestException("classification", "is required when the decision is MODIFY");
		}
		if (decision != ReviewDecision.MODIFY && classification != null) {
			throw new InvalidRequestException("classification", "is only allowed when the decision is MODIFY");
		}
	}

}
