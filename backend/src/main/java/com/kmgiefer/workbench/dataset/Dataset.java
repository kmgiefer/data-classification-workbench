package com.kmgiefer.workbench.dataset;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
public class Dataset {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String name;

	private String description;

	private String originalFilename;

	private long fileSizeBytes;

	private int rowCount;

	@CreationTimestamp
	private Instant createdAt;

	@UpdateTimestamp
	private Instant updatedAt;

	@OneToMany(mappedBy = "dataset", cascade = CascadeType.ALL)
	@OrderBy("position")
	private List<DatasetColumn> columns = new ArrayList<>();

	protected Dataset() {
		// for JPA
	}

	public Dataset(String name, String description, String originalFilename, long fileSizeBytes, int rowCount) {
		this.name = name;
		this.description = description;
		this.originalFilename = originalFilename;
		this.fileSizeBytes = fileSizeBytes;
		this.rowCount = rowCount;
	}

	/** Appends a column. Its position is the order in which it was added. */
	public void addColumn(DatasetColumn column) {
		column.attachTo(this, columns.size());
		columns.add(column);
	}

	public void rename(String newName) {
		name = newName;
	}

	/** @param newDescription blank removes the description */
	public void describe(String newDescription) {
		description = newDescription.isBlank() ? null : newDescription;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public String getOriginalFilename() {
		return originalFilename;
	}

	public long getFileSizeBytes() {
		return fileSizeBytes;
	}

	public int getRowCount() {
		return rowCount;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public List<DatasetColumn> getColumns() {
		return Collections.unmodifiableList(columns);
	}

}
