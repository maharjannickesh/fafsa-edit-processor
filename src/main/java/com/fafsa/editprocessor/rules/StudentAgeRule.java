package com.fafsa.editprocessor.rules;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;

import org.springframework.stereotype.Component;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.domain.StudentInfo;
import com.fafsa.editprocessor.engine.EditRule;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.Violation;

/**
 * Checks that the student's date of birth is present, a real ISO date, not in the future,
 * and that the student has reached the minimum age ({@code min-age} parameter) as of the
 * evaluation date. Messages never include the submitted date of birth.
 */
@Component
public class StudentAgeRule implements EditRule {

    private static final String MIN_AGE_PARAMETER = "min-age";
    private static final int DEFAULT_MIN_AGE = 14;

    private static final String FIELD = "studentInfo.dateOfBirth";
    private static final String FORMAT_REMEDIATION = "Enter the date of birth as YYYY-MM-DD";
    private static final String VERIFY_REMEDIATION = "Verify the date of birth";

    @Override
    public String id() {
        return "E001_STUDENT_MIN_AGE";
    }

    @Override
    public String description() {
        return "Student must be at least the minimum age";
    }

    @Override
    public RuleOutcome evaluate(FafsaApplication application, RuleContext context) {
        StudentInfo student = application == null ? null : application.studentInfo();
        String dateOfBirth = student == null ? null : student.dateOfBirth();
        if (dateOfBirth == null || dateOfBirth.isBlank()) {
            return failed("Date of birth is required", FORMAT_REMEDIATION);
        }

        LocalDate birthDate;
        try {
            birthDate = LocalDate.parse(dateOfBirth);
        } catch (DateTimeParseException e) {
            // Bad input is a validation result, not an error.
            return failed("Date of birth must be a valid date in YYYY-MM-DD format", FORMAT_REMEDIATION);
        }

        LocalDate evaluationDate = context.evaluationDate();
        if (birthDate.isAfter(evaluationDate)) {
            return failed("Date of birth cannot be in the future", VERIFY_REMEDIATION);
        }

        int minAge = context.parameters().getInt(MIN_AGE_PARAMETER, DEFAULT_MIN_AGE);
        int age = Period.between(birthDate, evaluationDate).getYears();
        if (age < minAge) {
            return failed("Student must be at least " + minAge + " years old", VERIFY_REMEDIATION);
        }
        return RuleOutcome.passed();
    }

    private static RuleOutcome failed(String message, String remediation) {
        return RuleOutcome.failed(new Violation(FIELD, message, remediation));
    }
}
