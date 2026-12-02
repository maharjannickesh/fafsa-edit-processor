package com.fafsa.editprocessor.domain;

public record StudentInfo(String firstName, String lastName, String ssn, String dateOfBirth) {

    /** Masks the SSN and omits the date of birth so a logged instance never exposes them. */
    @Override
    public String toString() {
        return "StudentInfo[firstName=" + firstName + ", lastName=" + lastName
                + ", ssn=" + SsnMasker.mask(ssn) + "]";
    }
}
