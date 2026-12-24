package com.kmgiefer.workbench.ingestion;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Accumulates the values of one column, using a bounded amount of memory. */
class ColumnProfiler {

	private static final int MAX_SAMPLES = 5;

	private static final int MAX_SAMPLE_LENGTH = 200;

	private static final int MAX_EVIDENCE = 1000;

	private static final Set<String> MISSING_MARKERS = Set.of("", "null", "n/a");

	private final String name;

	private final TypeInferrer typeInferrer = new TypeInferrer();

	private final Set<String> samples = new LinkedHashSet<>();

	private final List<String> evidence = new ArrayList<>();

	private int nullCount;

	ColumnProfiler(String name) {
		this.name = name;
	}

	void accept(String rawValue) {
		String value = rawValue.strip();
		if (MISSING_MARKERS.contains(value.toLowerCase(Locale.ROOT))) {
			nullCount++;
			return;
		}
		typeInferrer.accept(value);
		if (samples.size() < MAX_SAMPLES) {
			samples.add(shorten(value));
		}
		if (evidence.size() < MAX_EVIDENCE) {
			evidence.add(value);
		}
	}

	ColumnProfile profile() {
		return new ColumnProfile(name, typeInferrer.result(), nullCount, List.copyOf(samples), evidence);
	}

	/** Counts code points, not chars, so that characters such as emoji are never cut in half. */
	private static String shorten(String value) {
		if (value.codePointCount(0, value.length()) <= MAX_SAMPLE_LENGTH) {
			return value;
		}
		return value.substring(0, value.offsetByCodePoints(0, MAX_SAMPLE_LENGTH)) + "…";
	}

}
