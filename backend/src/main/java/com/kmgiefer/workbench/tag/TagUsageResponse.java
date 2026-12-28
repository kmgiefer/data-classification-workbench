package com.kmgiefer.workbench.tag;

/** @param columnCount how many columns, across all datasets, have the tag */
public record TagUsageResponse(long id, String name, TagColor color, long columnCount) {

}
