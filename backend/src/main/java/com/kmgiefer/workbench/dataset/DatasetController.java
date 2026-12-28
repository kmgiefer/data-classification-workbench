package com.kmgiefer.workbench.dataset;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;

import com.kmgiefer.workbench.classification.Classification;
import com.kmgiefer.workbench.common.NoNullCharacters;
import com.kmgiefer.workbench.common.PageResponse;
import com.kmgiefer.workbench.dataset.dto.DatasetResponse;
import com.kmgiefer.workbench.dataset.dto.DatasetSummaryResponse;
import com.kmgiefer.workbench.dataset.dto.DatasetUpdateRequest;
import com.kmgiefer.workbench.ingestion.InvalidCsvException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/datasets")
class DatasetController {

	/** Keeps page * size within the int offset that Spring Data supports. */
	private static final int MAX_PAGE = 1_000_000;

	private final DatasetUploadService uploads;

	private final DatasetService datasets;

	DatasetController(DatasetUploadService uploads, DatasetService datasets) {
		this.uploads = uploads;
		this.datasets = datasets;
	}

	@PostMapping
	ResponseEntity<DatasetResponse> upload(@RequestPart MultipartFile file,
			@RequestParam(required = false) @Size(max = 150) @NoNullCharacters String name,
			@RequestParam(required = false) @Size(max = 1000) @NoNullCharacters String description)
			throws IOException {
		try (InputStream content = file.getInputStream()) {
			DatasetResponse created = uploads.upload(content, file.getSize(), file.getOriginalFilename(), name,
					description);
			URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
				.path("/{id}")
				.buildAndExpand(created.id())
				.toUri();
			return ResponseEntity.created(location).body(created);
		}
	}

	@GetMapping
	PageResponse<DatasetSummaryResponse> list(
			@RequestParam(required = false) @Size(max = 100) @NoNullCharacters String q,
			@RequestParam(required = false) Classification classification,
			@RequestParam(required = false) Long tagId,
			@RequestParam(defaultValue = "0") @Min(0) @Max(MAX_PAGE) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return datasets.list(new DatasetFilter(q, classification, tagId), page, size);
	}

	@GetMapping("/{id}")
	DatasetResponse get(@PathVariable long id) {
		return datasets.get(id);
	}

	@PatchMapping("/{id}")
	DatasetResponse update(@PathVariable long id, @Valid @RequestBody DatasetUpdateRequest request) {
		return datasets.update(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable long id) {
		datasets.delete(id);
	}

	@ExceptionHandler
	ProblemDetail handleInvalidCsv(InvalidCsvException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage());
		problem.setTitle("Malformed CSV");
		problem.setProperty("code", "CSV_MALFORMED");
		problem.setProperty("errors", ex.errors());
		return problem;
	}

}
