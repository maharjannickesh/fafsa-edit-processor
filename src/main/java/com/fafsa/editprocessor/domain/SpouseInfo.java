package com.fafsa.editprocessor.domain;

public record SpouseInfo(String firstName, String lastName, String ssn) {

    /** Masks the SSN so a logged instance never exposes it. */
    @Override
    public String toString() {
        return "SpouseInfo[firstName=" + firstName + ", lastName=" + lastName
                + ", ssn=" + SsnMasker.mask(ssn) + "]";
    }
}
