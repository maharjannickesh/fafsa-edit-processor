package com.fafsa.editprocessor.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.domain.SpouseInfo;
import com.fafsa.editprocessor.domain.StudentInfo;
import com.fafsa.editprocessor.engine.EditRule;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.Violation;

/**
 * Checks that the student SSN is present and well formed, and that a spouse SSN,
 * when supplied, is well formed. A missing spouse SSN is reported by E007, not here.
 * Messages never include the submitted SSN.
 */
@Component
public class SsnFormatRule implements EditRule {

    private static final Pattern SSN_FORMAT = Pattern.compile("^(\\d{9}|\\d{3}-\\d{2}-\\d{4})$");

    private static final String STUDENT_FIELD = "studentInfo.ssn";
    private static final String SPOUSE_FIELD = "spouseInfo.ssn";
    private static final String REMEDIATION = "Enter the 9-digit Social Security Number";

    @Override
    public String id() {
        return "E002_SSN_FORMAT";
    }

    @Override
    public String description() {
        return "SSN must be 9 digits";
    }

    @Override
    public RuleOutcome evaluate(FafsaApplication application, RuleContext context) {
        List<Violation> violations = new ArrayList<>();

        StudentInfo student = application == null ? null : application.studentInfo();
        String studentSsn = student == null ? null : student.ssn();
        if (isBlank(studentSsn)) {
            violations.add(new Violation(STUDENT_FIELD, "Student SSN is required", REMEDIATION));
        } else if (!isWellFormed(studentSsn)) {
            violations.add(new Violation(STUDENT_FIELD,
                    "Student SSN must be 9 digits (e.g., 123456789 or 123-45-6789)", REMEDIATION));
        }

        SpouseInfo spouse = application == null ? null : application.spouseInfo();
        String spouseSsn = spouse == null ? null : spouse.ssn();
        if (!isBlank(spouseSsn) && !isWellFormed(spouseSsn)) {
            violations.add(new Violation(SPOUSE_FIELD,
                    "Spouse SSN must be 9 digits (e.g., 123456789 or 123-45-6789)", REMEDIATION));
        }

        return violations.isEmpty() ? RuleOutcome.passed() : RuleOutcome.failed(violations);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static boolean isWellFormed(String ssn) {
        return SSN_FORMAT.matcher(ssn).matches();
    }
}
