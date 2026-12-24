package com.kmgiefer.workbench.ingestion;

/** Declared from narrowest to widest; {@link TypeInferrer} relies on this order. */
public enum InferredType {

	INTEGER, DECIMAL, BOOLEAN, DATE, TIMESTAMP, STRING,

	/** Every value in the column was missing. */
	UNKNOWN

}
