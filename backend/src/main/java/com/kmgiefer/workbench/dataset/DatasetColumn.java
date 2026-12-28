package com.kmgiefer.workbench.dataset;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.kmgiefer.workbench.classification.Classification;
import com.kmgiefer.workbench.classification.Recommendation;
import com.kmgiefer.workbench.ingestion.InferredType;
import com.kmgiefer.workbench.tag.Tag;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;

@Entity
public class DatasetColumn {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Dataset dataset;

	private int position;

	private String name;

	@Enumerated(EnumType.STRING)
	private InferredType inferredType;

	private int nullCount;

	@Column(columnDefinition = "text[]")
	private List<String> sampleValues;

	@Enumerated(EnumType.STRING)
	private Classification recommendedClassification;

	@Column(precision = 3, scale = 2)
	private BigDecimal recommendationScore;

	@Column(columnDefinition = "text[]")
	private List<String> recommendationReasons;

	@Enumerated(EnumType.STRING)
	private ReviewStatus reviewStatus = ReviewStatus.PENDING;

	@Enumerated(EnumType.STRING)
	private Classification finalClassification;

	private Instant reviewedAt;

	@ManyToMany
	@JoinTable(name = "column_tag", joinColumns = @JoinColumn(name = "column_id"),
			inverseJoinColumns = @JoinColumn(name = "tag_id"))
	private Set<Tag> tags = new HashSet<>();

	protected DatasetColumn() {
		// for JPA
	}

	public DatasetColumn(String name, InferredType inferredType, int nullCount, List<String> sampleValues,
			Recommendation recommendation) {
		this.name = name;
		this.inferredType = inferredType;
		this.nullCount = nullCount;
		this.sampleValues = List.copyOf(sampleValues);
		this.recommendedClassification = recommendation.classification();
		this.recommendationScore = recommendation.score();
		this.recommendationReasons = recommendation.reasons();
	}

	void attachTo(Dataset dataset, int position) {
		this.dataset = dataset;
		this.position = position;
	}

	/** Confirms the recommendation. */
	public void accept() {
		decide(ReviewStatus.ACCEPTED, recommendedClassification);
	}

	/** Leaves the column unclassified. */
	public void reject() {
		decide(ReviewStatus.REJECTED, null);
	}

	/** Uses the reviewer's own choice. Choosing the recommended classification counts as accepting it. */
	public void classifyAs(Classification classification) {
		if (classification == recommendedClassification) {
			accept();
		}
		else {
			decide(ReviewStatus.MODIFIED, classification);
		}
	}

	private void decide(ReviewStatus status, Classification classification) {
		reviewStatus = status;
		finalClassification = classification;
		reviewedAt = Instant.now();
	}

	public void replaceTags(Collection<Tag> newTags) {
		tags.clear();
		tags.addAll(newTags);
	}

	public Long getId() {
		return id;
	}

	public int getPosition() {
		return position;
	}

	public String getName() {
		return name;
	}

	public InferredType getInferredType() {
		return inferredType;
	}

	public int getNullCount() {
		return nullCount;
	}

	public List<String> getSampleValues() {
		return sampleValues;
	}

	public Recommendation getRecommendation() {
		return new Recommendation(recommendedClassification, recommendationScore, recommendationReasons);
	}

	public ReviewStatus getReviewStatus() {
		return reviewStatus;
	}

	public Classification getFinalClassification() {
		return finalClassification;
	}

	/** What to show and filter by: the reviewer's decision, or the recommendation until there is one. */
	public Classification getEffectiveClassification() {
		return reviewStatus == ReviewStatus.PENDING ? recommendedClassification : finalClassification;
	}

	public Instant getReviewedAt() {
		return reviewedAt;
	}

	public Set<Tag> getTags() {
		return Collections.unmodifiableSet(tags);
	}

}
