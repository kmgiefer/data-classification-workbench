package com.kmgiefer.workbench.dataset;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import com.kmgiefer.workbench.classification.Classification;
import com.kmgiefer.workbench.common.NotFoundException;
import com.kmgiefer.workbench.common.PageResponse;
import com.kmgiefer.workbench.dataset.DatasetRepository.ColumnCount;
import com.kmgiefer.workbench.dataset.dto.DatasetResponse;
import com.kmgiefer.workbench.dataset.dto.DatasetSummaryResponse;
import com.kmgiefer.workbench.dataset.dto.DatasetUpdateRequest;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DatasetService {

	/** The id breaks ties, so a dataset never appears on two pages. */
	private static final Sort NEWEST_FIRST = Sort.by("createdAt", "id").descending();

	private final DatasetRepository datasets;

	private final EntityManager entityManager;

	DatasetService(DatasetRepository datasets, EntityManager entityManager) {
		this.datasets = datasets;
		this.entityManager = entityManager;
	}

	public PageResponse<DatasetSummaryResponse> list(DatasetFilter filter, int page, int size) {
		Page<Dataset> found = datasets.findAll(filter.toSpecification(),
				PageRequest.of(page, size, NEWEST_FIRST));
		Map<Long, List<ColumnCount>> counts = datasets.countColumns(found.map(Dataset::getId).toList())
			.stream()
			.collect(Collectors.groupingBy(ColumnCount::datasetId));
		return PageResponse.of(found,
				found.map(dataset -> summarize(dataset, counts.getOrDefault(dataset.getId(), List.of()))).toList());
	}

	public DatasetResponse get(long id) {
		return datasets.findById(id)
			.map(DatasetResponse::from)
			.orElseThrow(() -> new NotFoundException("Dataset", id));
	}

	/**
	 * Stores the dataset and reads it back, so the response is exactly what later requests return.
	 * Both happen in one transaction: if the read fails, nothing is stored.
	 */
	@Transactional
	public DatasetResponse create(Dataset dataset) {
		return saveAndReadBack(dataset);
	}

	@Transactional
	public DatasetResponse update(long id, DatasetUpdateRequest request) {
		Dataset dataset = datasets.findById(id).orElseThrow(() -> new NotFoundException("Dataset", id));
		if (request.name() != null) {
			dataset.rename(request.name());
		}
		if (request.description() != null) {
			dataset.describe(request.description());
		}
		return saveAndReadBack(dataset);
	}

	@Transactional
	public void delete(long id) {
		if (datasets.deleteDataset(id) == 0) {
			throw new NotFoundException("Dataset", id);
		}
	}

	private DatasetResponse saveAndReadBack(Dataset dataset) {
		long id = datasets.saveAndFlush(dataset).getId();
		entityManager.clear();
		return get(id);
	}

	private static DatasetSummaryResponse summarize(Dataset dataset, List<ColumnCount> counts) {
		List<Classification> classifications = counts.stream()
			.map(ColumnCount::classification)
			.filter(Objects::nonNull)
			.sorted()
			.toList();
		return new DatasetSummaryResponse(dataset.getId(), dataset.getName(), dataset.getRowCount(),
				counts.stream().mapToLong(ColumnCount::columns).sum(),
				counts.stream().mapToLong(ColumnCount::pending).sum(), classifications, dataset.getCreatedAt());
	}

}
