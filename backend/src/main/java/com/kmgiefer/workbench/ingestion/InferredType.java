package com.kmgiefer.workbench.ingestion;

public enum InferredType {

	INTEGER, DECIMAL, BOOLEAN, DATE, TIMESTAMP, STRING,

	/** Every value in the column was missing. */
	UNKNOWN

}
