package com.kmgiefer.workbench.ingestion;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.CharacterCodingException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.kmgiefer.workbench.ingestion.CsvRowReader.Row;
import org.apache.commons.csv.CSVException;

/**
 * Reads a comma-separated UTF-8 file with a header row and describes its columns. Any malformed
 * row rejects the whole file, because skipping rows would make the catalog quietly wrong.
 */
public class CsvProfiler {

	private static final int MAX_COLUMNS = 200;

	private static final int MAX_NAME_LENGTH = 255;

	private static final int MAX_ERRORS = 10;

	/**
	 * Profiles the whole stream without closing it.
	 * @throws InvalidCsvException if the content is not usable CSV
	 * @throws IOException if the stream cannot be read
	 */
	public CsvProfile profile(InputStream input) throws IOException {
		try {
			return profile(new CsvRowReader(input));
		}
		catch (CharacterCodingException ex) {
			throw new InvalidCsvException("The file is not valid UTF-8 text.");
		}
	}

	private CsvProfile profile(CsvRowReader rows) throws IOException {
		List<ColumnProfiler> columns = List.of();
		List<CsvError> errors = new ArrayList<>();
		int rowCount = 0;
		try {
			columns = readHeader(rows.next());
			Row row;
			while (errors.size() < MAX_ERRORS && (row = rows.next()) != null) {
				rowCount++;
				rejectBinary(row);
				if (row.values().size() == columns.size()) {
					addValues(row, columns);
				}
				else {
					errors.add(new CsvError(row.line(),
							"Expected %d columns but found %d".formatted(columns.size(), row.values().size())));
				}
			}
		}
		catch (CSVException ex) {
			errors.add(new CsvError(rows.nextLine(), "A quoted value is not closed correctly"));
		}
		rejectIfAny(errors);
		if (rowCount == 0) {
			throw new InvalidCsvException("The file has a header but no data rows.");
		}
		return new CsvProfile(rowCount, columns.stream().map(ColumnProfiler::profile).toList());
	}

	private static List<ColumnProfiler> readHeader(Row header) {
		if (header == null) {
			throw new InvalidCsvException("The file is empty.");
		}
		rejectBinary(header);
		List<String> names = header.values().stream().map(String::strip).toList();
		rejectIfAny(findHeaderProblems(names).stream()
			.limit(MAX_ERRORS)
			.map(problem -> new CsvError(header.line(), problem))
			.toList());
		return names.stream().map(ColumnProfiler::new).toList();
	}

	private static List<String> findHeaderProblems(List<String> names) {
		if (names.size() > MAX_COLUMNS) {
			return List.of("The file has %d columns; the limit is %d".formatted(names.size(), MAX_COLUMNS));
		}
		if (names.size() == 1 && (names.getFirst().contains(";") || names.getFirst().contains("\t"))) {
			return List.of("Columns must be separated by commas");
		}
		List<String> problems = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		for (int i = 0; i < names.size(); i++) {
			String name = names.get(i);
			if (name.isEmpty()) {
				problems.add("Column %d has no name".formatted(i + 1));
			}
			else if (name.length() > MAX_NAME_LENGTH) {
				problems.add("The name of column %d is longer than %d characters".formatted(i + 1, MAX_NAME_LENGTH));
			}
			else if (!seen.add(name)) {
				problems.add("Column name '%s' appears more than once".formatted(name));
			}
		}
		return problems;
	}

	private static void addValues(Row row, List<ColumnProfiler> columns) {
		for (int i = 0; i < columns.size(); i++) {
			columns.get(i).accept(row.values().get(i));
		}
	}

	/** NUL is valid UTF-8 but never appears in real text, and PostgreSQL cannot store it. */
	private static void rejectBinary(Row row) {
		if (row.values().stream().anyMatch(value -> value.indexOf('\0') >= 0)) {
			throw new InvalidCsvException("The file contains binary data.");
		}
	}

	private static void rejectIfAny(List<CsvError> errors) {
		if (!errors.isEmpty()) {
			throw new InvalidCsvException("The file could not be read as CSV.", errors);
		}
	}

}
