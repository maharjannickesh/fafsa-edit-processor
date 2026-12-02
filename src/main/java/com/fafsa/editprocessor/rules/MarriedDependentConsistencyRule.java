package com.fafsa.editprocessor.rules;

import org.springframework.stereotype.Component;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.engine.EditRule;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.Severity;
import com.fafsa.editprocessor.engine.Violation;

/**
 * Flags a student who is both married and marked dependent. Marriage confers
 * independence for federal student aid, so this is surfaced as a WARNING for review
 * rather than a REJECT.
 */
@Component
public class MarriedDependentConsistencyRule implements EditRule {

    @Override
    public String id() {
        return "E008_MARRIED_DEPENDENT_CONSISTENCY";
    }

    @Override
    public String description() {
        return "Married students are considered independent under FAFSA rules";
    }

    @Override
    public Severity defaultSeverity() {
        return Severity.WARNING;
    }

    @Override
    public RuleOutcome evaluate(FafsaApplication application, RuleContext context) {
        if (application == null || !(application.isMarried() && application.isDependent())) {
            return RuleOutcome.notApplicable("Applies only to married students marked dependent");
        }
        return RuleOutcome.failed(new Violation("dependencyStatus",
                "Student is married but marked dependent; married students are considered independent"
                        + " for federal student aid",
                "Confirm marital status, or change dependency status to independent"));
    }
}
