package com.kmgiefer.workbench.tag;

public record TagResponse(long id, String name, TagColor color) {

	public static TagResponse from(Tag tag) {
		return new TagResponse(tag.getId(), tag.getName(), tag.getColor());
	}

}
