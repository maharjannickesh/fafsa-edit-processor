package com.fafsa.editprocessor.domain;

public record FafsaApplication(
        StudentInfo studentInfo,
        String dependencyStatus,
        String maritalStatus,
        SpouseInfo spouseInfo,
        Household household,
        Income income,
        String stateOfResidence) {

    public boolean isDependent() {
        return "dependent".equalsIgnoreCase(dependencyStatus);
    }

    public boolean isMarried() {
        return "married".equalsIgnoreCase(maritalStatus);
    }
}
