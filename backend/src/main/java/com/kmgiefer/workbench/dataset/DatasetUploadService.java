package com.kmgiefer.workbench.dataset;

import java.io.IOException;
import java.io.InputStream;

import com.kmgiefer.workbench.classification.ClassificationEngine;
import com.kmgiefer.workbench.classification.ColumnEvidence;
import com.kmgiefer.workbench.dataset.dto.DatasetResponse;
import com.kmgiefer.workbench.ingestion.ColumnProfile;
import com.kmgiefer.workbench.ingestion.CsvProfile;
import com.kmgiefer.workbench.ingestion.CsvProfiler;
import com.kmgiefer.workbench.ingestion.InferredType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Turns an uploaded file into a stored dataset. Deliberately not transactional: parsing can take
 * a while and must not hold a database connection. The save is a single transaction by itself.
 */
@Service
public class DatasetUploadService {

	private static final int MAX_NAME_LENGTH = 150;

	private static final int MAX_FILENAME_LENGTH = 255;

	private final CsvProfiler profiler = new CsvProfiler();

	private final ClassificationEngine engine = ClassificationEngine.withDefaultRules();

	private final DatasetRepository datasets;

	private final DatasetService datasetService;

	DatasetUploadService(DatasetRepository datasets, DatasetService datasetService) {
		this.datasets = datasets;
		this.datasetService = datasetService;
	}

	/**
	 * Profiles, classifies and stores a CSV file.
	 * @param name dataset name; when blank, it is taken from the filename
	 */
	public DatasetResponse upload(InputStream content, long sizeBytes, String originalFilename, String name,
			String description) throws IOException {
		CsvProfile profile = profiler.profile(content);

		String filename = cleanFilename(originalFilename);
		Dataset dataset = new Dataset(StringUtils.hasText(name) ? name.strip() : nameFrom(filename),
				StringUtils.hasText(description) ? description.strip() : null, filename, sizeBytes,
				profile.rowCount());
		profile.columns().forEach(column -> dataset.addColumn(classify(column)));
		long id = datasets.save(dataset).getId();

		// Read it back, so the response is exactly what later requests will return.
		return datasetService.get(id);
	}

	private DatasetColumn classify(ColumnProfile column) {
		ColumnEvidence evidence = new ColumnEvidence(column.name(), column.inferredType() == InferredType.BOOLEAN,
				column.evidence());
		return new DatasetColumn(column.name(), column.inferredType(), column.nullCount(), column.sampleValues(),
				engine.classify(evidence));
	}

	/** Browsers normally send a bare name, but the value is client-controlled and may contain a path. */
	private static String cleanFilename(String original) {
		String filename = original == null ? "" : original.replaceAll("\\p{Cntrl}", "");
		filename = filename.substring(Math.max(filename.lastIndexOf('/'), filename.lastIndexOf('\\')) + 1).strip();
		return filename.isEmpty() ? "upload.csv" : shorten(filename, MAX_FILENAME_LENGTH);
	}

	private static String nameFrom(String filename) {
		String name = filename.replaceFirst("(?i)\\.csv$", "").strip();
		return shorten(name.isEmpty() ? filename : name, MAX_NAME_LENGTH);
	}

	private static String shorten(String text, int maxLength) {
		return text.length() <= maxLength ? text : text.substring(0, maxLength);
	}

}
