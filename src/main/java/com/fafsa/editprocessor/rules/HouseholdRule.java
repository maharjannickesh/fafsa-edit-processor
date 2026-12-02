package com.fafsa.editprocessor.rules;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.domain.Household;
import com.fafsa.editprocessor.engine.EditRule;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.Violation;

/**
 * Checks that both household counts are present and sensible, and that the number in
 * college does not exceed the number in the household.
 */
@Component
public class HouseholdRule implements EditRule {

    private static final String HOUSEHOLD_FIELD = "household.numberInHousehold";
    private static final String COLLEGE_FIELD = "household.numberInCollege";

    @Override
    public String id() {
        return "E005_HOUSEHOLD_COLLEGE_COUNT";
    }

    @Override
    public String description() {
        return "Number in college cannot exceed number in household";
    }

    @Override
    public RuleOutcome evaluate(FafsaApplication application, RuleContext context) {
        Household household = application == null ? null : application.household();
        Integer inHousehold = household == null ? null : household.numberInHousehold();
        Integer inCollege = household == null ? null : household.numberInCollege();

        List<Violation> violations = new ArrayList<>();

        if (inHousehold == null) {
            violations.add(new Violation(HOUSEHOLD_FIELD, "Number in household is required",
                    "Enter the number of people in the household"));
        } else if (inHousehold < 1) {
            violations.add(new Violation(HOUSEHOLD_FIELD, "Number in household must be at least 1",
                    "Count the applicant as a member of the household"));
        }

        if (inCollege == null) {
            violations.add(new Violation(COLLEGE_FIELD, "Number in college is required",
                    "Enter the number of household members in college"));
        } else if (inCollege < 0) {
            violations.add(new Violation(COLLEGE_FIELD, "Number in college cannot be negative",
                    "Enter 0 or a positive number"));
        }

        if (violations.isEmpty() && inCollege > inHousehold) {
            violations.add(new Violation(COLLEGE_FIELD,
                    "Number in college (" + inCollege + ") cannot exceed number in household (" + inHousehold + ")",
                    "Check both household counts"));
        }

        return violations.isEmpty() ? RuleOutcome.passed() : RuleOutcome.failed(violations);
    }
}
