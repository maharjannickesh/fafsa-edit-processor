package com.fafsa.editprocessor.api;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.engine.RuleEngine;
import com.fafsa.editprocessor.engine.ValidationReport;

@RestController
@RequestMapping("/api/v1/applications")
public class ValidationController {

    private final RuleEngine ruleEngine;

    public ValidationController(RuleEngine ruleEngine) {
        this.ruleEngine = ruleEngine;
    }

    /**
     * Evaluates an application against every edit rule. Returns 200 even when the report
     * status is INVALID: a rule failure is a successful evaluation, not a client error.
     */
    @PostMapping(path = "/validate", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ValidationReport validate(@RequestBody FafsaApplication application) {
        return ruleEngine.evaluate(application);
    }
}
