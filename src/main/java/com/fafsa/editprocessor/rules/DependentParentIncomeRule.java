package com.fafsa.editprocessor.rules;

import org.springframework.stereotype.Component;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.domain.Income;
import com.fafsa.editprocessor.engine.EditRule;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.Violation;

/**
 * Requires parent income for dependent students. Zero is a valid amount; negative
 * amounts are reported by E004, not here.
 */
@Component
public class DependentParentIncomeRule implements EditRule {

    @Override
    public String id() {
        return "E003_DEPENDENT_PARENT_INCOME";
    }

    @Override
    public String description() {
        return "Parent income is required for dependent students";
    }

    @Override
    public RuleOutcome evaluate(FafsaApplication application, RuleContext context) {
        if (application == null || !application.isDependent()) {
            return RuleOutcome.notApplicable("Applies only to dependent students");
        }

        Income income = application.income();
        if (income == null || income.parentIncome() == null) {
            return RuleOutcome.failed(new Violation("income.parentIncome",
                    "Parent income is required for dependent students",
                    "Enter parent income; enter 0 if parents had no income"));
        }
        return RuleOutcome.passed();
    }
}
