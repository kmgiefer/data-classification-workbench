package com.kmgiefer.workbench.ingestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CsvProfilerTest {

	private final CsvProfiler profiler = new CsvProfiler();

	@Nested
	class ValidFiles {

		@Test
		void profilesEachColumnInOrder() throws IOException {
			CsvProfile profile = profile("""
					id,zip,joined
					1,02134,2024-01-31
					2,,2024-02-01
					3,10001,N/A
					""");

			assertThat(profile.rowCount()).isEqualTo(3);
			assertThat(profile.columns()).extracting(ColumnProfile::name).containsExactly("id", "zip", "joined");
			assertThat(profile.columns()).extracting(ColumnProfile::inferredType)
				.containsExactly(InferredType.INTEGER, InferredType.STRING, InferredType.DATE);
			assertThat(profile.columns()).extracting(ColumnProfile::nullCount).containsExactly(0, 1, 1);
			assertThat(profile.columns().get(1).sampleValues()).containsExactly("02134", "10001");
		}

		@Test
		void readsQuotedCommasQuotesAndLineBreaks() throws IOException {
			ColumnProfile notes = profile("id,notes\n1,\"a, \"\"b\"\"\nc\"\n").columns().get(1);

			assertThat(notes.sampleValues()).containsExactly("a, \"b\"\nc");
		}

		@ParameterizedTest
		@ValueSource(strings = { "\uFEFFid,name\n1,Ana\n", "id,name\r\n1,Ana\r\n", "id,name\n1,Ana",
				" id , name \n 1 , Ana \n", "id,name\n\n1,Ana\n\n\n" })
		void toleratesHarmlessFormattingDifferences(String csv) throws IOException {
			CsvProfile profile = profile(csv);

			assertThat(profile.rowCount()).isEqualTo(1);
			assertThat(profile.columns()).extracting(ColumnProfile::name).containsExactly("id", "name");
			assertThat(profile.columns().get(0).inferredType()).isEqualTo(InferredType.INTEGER);
			assertThat(profile.columns().get(1).sampleValues()).containsExactly("Ana");
		}

		@Test
		void treatsAColumnOfMissingValuesAsUnknown() throws IOException {
			ColumnProfile fax = profile("id,fax\n1,\n2,NULL\n3,n/a\n4,   \n").columns().get(1);

			assertThat(fax.inferredType()).isEqualTo(InferredType.UNKNOWN);
			assertThat(fax.nullCount()).isEqualTo(4);
			assertThat(fax.sampleValues()).isEmpty();
		}

		@Test
		void keepsTheFirstFiveDistinctSamples() throws IOException {
			ColumnProfile column = profile("v\na\na\nb\nc\nd\ne\nf\n").columns().getFirst();

			assertThat(column.sampleValues()).containsExactly("a", "b", "c", "d", "e");
		}

		@Test
		void shortensLongSamplesWithoutSplittingACharacter() throws IOException {
			ColumnProfile column = profile("v\n" + "😀".repeat(300) + "\n").columns().getFirst();

			assertThat(column.sampleValues()).containsExactly("😀".repeat(200) + "…");
		}

		@Test
		void limitsEvidenceButInfersTheTypeFromEveryRow() throws IOException {
			String numbers = IntStream.range(0, 1500).mapToObj(Integer::toString).collect(Collectors.joining("\n"));

			ColumnProfile column = profile("v\n" + numbers + "\noops\n").columns().getFirst();

			assertThat(column.evidence()).hasSize(1000);
			assertThat(column.inferredType()).isEqualTo(InferredType.STRING);
		}

		@Test
		void doesNotRevealValuesWhenPrinted() throws IOException {
			assertThat(profile("email\nana@example.com\n").toString()).contains("email").doesNotContain("ana@");
		}

	}

	@Nested
	class InvalidFiles {

		@ParameterizedTest
		@ValueSource(strings = { "", "\n\n", "\uFEFF" })
		void rejectsAnEmptyFile(String csv) {
			assertThat(rejection(csv)).hasMessage("The file is empty.");
		}

		@Test
		void rejectsAHeaderWithoutData() {
			assertThat(rejection("id,name\n")).hasMessage("The file has a header but no data rows.");
		}

		@Test
		void reportsEveryHeaderProblem() {
			assertThat(rejection("id,,id," + "x".repeat(256) + "\n1,2,3,4\n").errors()).containsExactly(
					new CsvError(1, "Column 2 has no name"),
					new CsvError(1, "Column name 'id' appears more than once"),
					new CsvError(1, "The name of column 4 is longer than 255 characters"));
		}

		@Test
		void rejectsTooManyColumns() {
			String header = IntStream.rangeClosed(1, 201).mapToObj(i -> "c" + i).collect(Collectors.joining(","));

			assertThat(rejection(header + "\n").errors())
				.containsExactly(new CsvError(1, "The file has 201 columns; the limit is 200"));
		}

		@ParameterizedTest
		@ValueSource(strings = { "id;name\n1;Ana\n", "id\tname\n1\tAna\n" })
		void recognizesOtherDelimiters(String csv) {
			assertThat(rejection(csv).errors())
				.containsExactly(new CsvError(1, "Columns must be separated by commas"));
		}

		@Test
		void reportsRowsOfTheWrongWidthByLine() {
			assertThat(rejection("a,b\n1,2\n1\n1,2\n1,2,3\n").errors()).containsExactly(
					new CsvError(3, "Expected 2 columns but found 1"),
					new CsvError(5, "Expected 2 columns but found 3"));
		}

		@Test
		void countsLinesInsideQuotedValuesAndBlankLines() {
			assertThat(rejection("a,b\n1,\"x\ny\"\n\n\"p\nq\"\n").errors())
				.containsExactly(new CsvError(5, "Expected 2 columns but found 1"));
		}

		@Test
		void stopsAfterTenErrors() {
			assertThat(rejection("a,b\n" + "1\n".repeat(50)).errors()).hasSize(10);
		}

		@ParameterizedTest
		@ValueSource(strings = { "a,b\n1,2\n3,\"never closed\n5,6\n", "a,b\n1,2\n3,\"closed\"early\n" })
		void reportsBrokenQuotesAtTheRowWhereTheyStart(String csv) {
			assertThat(rejection(csv).errors()).containsExactly(new CsvError(3, "A quoted value is not closed correctly"));
		}

		@Test
		void keepsEarlierErrorsWhenAQuoteIsBroken() {
			assertThat(rejection("a,b\n1\n3,\"never closed\n").errors()).extracting(CsvError::line)
				.containsExactly(2L, 3L);
		}

		@Test
		void rejectsTextThatIsNotUtf8() {
			byte[] windows1252 = "name\nJosé\n".getBytes(StandardCharsets.ISO_8859_1);

			assertThat(rejection(windows1252)).hasMessage("The file is not valid UTF-8 text.");
		}

		@Test
		void rejectsBinaryContent() {
			assertThat(rejection("a,b\n1,x\0y\n")).hasMessage("The file contains binary data.");
			assertThat(rejection("a,b\0\n1,2\n")).hasMessage("The file contains binary data.");
		}

		@Test
		void doesNotBlameTheFileWhenReadingFails() {
			InputStream broken = new InputStream() {
				@Override
				public int read() throws IOException {
					throw new IOException("disk failure");
				}
			};

			assertThatThrownBy(() -> profiler.profile(broken)).isInstanceOf(IOException.class)
				.hasMessage("disk failure");
		}

		private InvalidCsvException rejection(String csv) {
			return rejection(csv.getBytes(StandardCharsets.UTF_8));
		}

		private InvalidCsvException rejection(byte[] csv) {
			return catchThrowableOfType(InvalidCsvException.class,
					() -> profiler.profile(new ByteArrayInputStream(csv)));
		}

	}

	private CsvProfile profile(String csv) throws IOException {
		return profiler.profile(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
	}

}
