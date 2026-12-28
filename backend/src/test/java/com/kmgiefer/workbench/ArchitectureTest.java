package com.kmgiefer.workbench;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Keeps the module boundaries described in CLAUDE.md. */
class ArchitectureTest {

	private static final String BASE = "com.kmgiefer.workbench.";

	private static final Path SOURCES = Path.of("src/main/java", BASE.replace('.', '/'));

	private static final Pattern IMPORT = Pattern.compile("^import (?:static )?([\\w.*]+);", Pattern.MULTILINE);

	@ParameterizedTest
	@CsvSource({ "ingestion, org.apache.commons.csv.", "classification, java." })
	void coreLogicIsPlainJava(String feature, String allowedLibrary) throws IOException {
		assertThat(importsOf(feature)).isNotEmpty()
			.allMatch(name -> name.startsWith("java.") || name.startsWith(allowedLibrary)
					|| name.startsWith(BASE + feature + "."));
	}

	@ParameterizedTest
	@CsvSource({ "tag, tag|common", "common, common", "dataset, dataset|ingestion|classification|tag|common" })
	void featuresUseOnlyTheirAllowedNeighbors(String feature, String allowed) throws IOException {
		assertThat(importsOf(feature)).isNotEmpty()
			.filteredOn(name -> name.startsWith(BASE))
			.allMatch(name -> name.substring(BASE.length()).matches("(" + allowed + ")\\..*"));
	}

	private static List<String> importsOf(String feature) throws IOException {
		try (Stream<Path> files = Files.walk(SOURCES.resolve(feature))) {
			return files.filter(file -> file.toString().endsWith(".java")).flatMap(ArchitectureTest::imports).toList();
		}
	}

	private static Stream<String> imports(Path file) {
		try {
			return IMPORT.matcher(Files.readString(file)).results().map(match -> match.group(1));
		}
		catch (IOException ex) {
			throw new java.io.UncheckedIOException(ex);
		}
	}

}
