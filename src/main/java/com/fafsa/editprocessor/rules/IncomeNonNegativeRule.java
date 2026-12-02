package com.fafsa.editprocessor.rules;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.domain.Income;
import com.fafsa.editprocessor.engine.EditRule;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.Violation;

/**
 * Checks that every reported income value is zero or positive. Missing income values
 * are not this rule's concern.
 */
@Component
public class IncomeNonNegativeRule implements EditRule {

    private static final String REMEDIATION = "Enter 0 or a positive amount";

    @Override
    public String id() {
        return "E004_INCOME_NON_NEGATIVE";
    }

    @Override
    public String description() {
        return "Income values cannot be negative";
    }

    @Override
    public RuleOutcome evaluate(FafsaApplication application, RuleContext context) {
        Income income = application == null ? null : application.income();
        if (income == null) {
            return RuleOutcome.notApplicable("No income reported");
        }

        List<Violation> violations = new ArrayList<>();
        check(violations, "income.studentIncome", "Student", income.studentIncome());
        check(violations, "income.parentIncome", "Parent", income.parentIncome());
        check(violations, "income.spouseIncome", "Spouse", income.spouseIncome());

        return violations.isEmpty() ? RuleOutcome.passed() : RuleOutcome.failed(violations);
    }

    private static void check(List<Violation> violations, String field, String label, BigDecimal amount) {
        if (amount != null && amount.signum() < 0) {
            violations.add(new Violation(field, label + " income cannot be negative", REMEDIATION));
        }
    }
}
