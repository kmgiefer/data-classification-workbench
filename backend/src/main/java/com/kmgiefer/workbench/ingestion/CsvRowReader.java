package com.kmgiefer.workbench.ingestion;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.List;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/** Reads rows with the line each one starts on. Blank lines are skipped. */
class CsvRowReader {

	private static final char BYTE_ORDER_MARK = '\uFEFF';

	private final CSVParser parser;

	private final Iterator<CSVRecord> records;

	private long nextLine = 1;

	CsvRowReader(InputStream input) throws IOException {
		// Passing a decoder, not a charset, makes invalid bytes fail instead of becoming "�".
		Reader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8.newDecoder()));
		skipByteOrderMark(reader);
		parser = CSVParser.parse(reader, CSVFormat.RFC4180);
		records = parser.iterator();
	}

	/** Returns the next row, or null at the end of the file. */
	Row next() throws IOException {
		try {
			while (records.hasNext()) {
				List<String> values = records.next().toList();
				long line = nextLine;
				nextLine = parser.getCurrentLineNumber() + 1;
				if (!isBlankLine(values)) {
					return new Row(line, values);
				}
			}
			return null;
		}
		catch (UncheckedIOException ex) {
			throw ex.getCause();
		}
	}

	/** The line where the next row starts, which is also where a row that failed to parse began. */
	long nextLine() {
		return nextLine;
	}

	private static boolean isBlankLine(List<String> values) {
		return values.size() == 1 && values.getFirst().isEmpty();
	}

	private static void skipByteOrderMark(Reader reader) throws IOException {
		reader.mark(1);
		if (reader.read() != BYTE_ORDER_MARK) {
			reader.reset();
		}
	}

	record Row(long line, List<String> values) {

	}

}
