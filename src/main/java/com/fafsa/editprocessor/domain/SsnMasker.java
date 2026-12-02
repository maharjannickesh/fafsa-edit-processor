package com.fafsa.editprocessor.domain;

/** Masks Social Security Numbers so they are safe to log or display. */
public final class SsnMasker {

    private static final String FULLY_MASKED = "***-**-****";

    private SsnMasker() {
    }

    /**
     * Returns the SSN masked to its last four digits, e.g. {@code ***-**-6789}. Values with
     * fewer than four digits are masked completely; {@code null} stays {@code null}.
     */
    public static String mask(String ssn) {
        if (ssn == null) {
            return null;
        }
        String digits = ssn.replaceAll("\\D", "");
        if (digits.length() < 4) {
            return FULLY_MASKED;
        }
        return "***-**-" + digits.substring(digits.length() - 4);
    }
}
