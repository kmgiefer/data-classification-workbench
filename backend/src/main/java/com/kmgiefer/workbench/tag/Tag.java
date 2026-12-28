package com.kmgiefer.workbench.tag;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Tag {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String name;

	@Enumerated(EnumType.STRING)
	private TagColor color;

	protected Tag() {
		// for JPA
	}

	public Tag(String name, TagColor color) {
		this.name = name;
		this.color = color;
	}

	public void change(String newName, TagColor newColor) {
		name = newName;
		color = newColor;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public TagColor getColor() {
		return color;
	}

}
