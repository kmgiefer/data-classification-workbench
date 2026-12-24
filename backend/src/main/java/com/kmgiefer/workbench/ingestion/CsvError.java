package com.kmgiefer.workbench.ingestion;

/** One problem in an uploaded file, at a line number counted from 1. */
public record CsvError(long line, String message) {

}
