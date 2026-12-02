package com.fafsa.editprocessor.rules;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.domain.SpouseInfo;
import com.fafsa.editprocessor.engine.EditRule;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.Violation;

/**
 * Requires spouse first name, last name, and SSN for married students. The SSN's
 * format is checked by E002, not here.
 */
@Component
public class MarriedSpouseInfoRule implements EditRule {

    @Override
    public String id() {
        return "E007_MARRIED_SPOUSE_INFO";
    }

    @Override
    public String description() {
        return "Spouse information is required for married students";
    }

    @Override
    public RuleOutcome evaluate(FafsaApplication application, RuleContext context) {
        if (application == null || !application.isMarried()) {
            return RuleOutcome.notApplicable("Applies only to married students");
        }

        SpouseInfo spouse = application.spouseInfo();
        if (spouse == null) {
            return RuleOutcome.failed(new Violation("spouseInfo",
                    "Spouse information is required for married students",
                    "Provide spouse first name, last name, and SSN"));
        }

        List<Violation> violations = new ArrayList<>();
        require(violations, "spouseInfo.firstName", spouse.firstName(), "Spouse first name is required",
                "Enter the spouse's first name");
        require(violations, "spouseInfo.lastName", spouse.lastName(), "Spouse last name is required",
                "Enter the spouse's last name");
        require(violations, "spouseInfo.ssn", spouse.ssn(), "Spouse SSN is required",
                "Enter the spouse's 9-digit Social Security Number");

        return violations.isEmpty() ? RuleOutcome.passed() : RuleOutcome.failed(violations);
    }

    private static void require(List<Violation> violations, String field, String value, String message,
            String remediation) {
        if (value == null || value.isBlank()) {
            violations.add(new Violation(field, message, remediation));
        }
    }
}
