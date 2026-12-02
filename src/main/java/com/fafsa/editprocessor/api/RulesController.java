package com.fafsa.editprocessor.api;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fafsa.editprocessor.engine.RuleEngine;

@RestController
@RequestMapping("/api/v1/rules")
public class RulesController {

    private final RuleEngine ruleEngine;

    public RulesController(RuleEngine ruleEngine) {
        this.ruleEngine = ruleEngine;
    }

    /** Lists every known rule with its active severity, parameters, and enabled flag. */
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public RuleCatalog rules() {
        List<RuleDescriptor> rules = ruleEngine.configuredRules().stream()
                .map(configured -> new RuleDescriptor(configured.rule().id(), configured.rule().description(),
                        configured.severity(), configured.enabled(), configured.parameters().values()))
                .toList();
        return new RuleCatalog(ruleEngine.ruleSetVersion(), rules);
    }
}
