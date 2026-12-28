package com.kmgiefer.workbench.dataset.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

/** @param tagIds the complete set of tags the column should have; empty removes them all */
public record TagAssignmentRequest(@NotNull List<@NotNull Long> tagIds) {

}
