package com.fafsa.editprocessor.engine;

/** Counts of rule outcomes for one evaluation. */
public record Summary(int evaluated, int passed, int failed, int notApplicable, int skipped) {
}
