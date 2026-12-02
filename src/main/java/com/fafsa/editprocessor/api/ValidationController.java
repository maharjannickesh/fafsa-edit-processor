package com.fafsa.editprocessor.api;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fafsa.editprocessor.config.BatchProperties;
import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.engine.ApplicationStatus;
import com.fafsa.editprocessor.engine.RuleEngine;
import com.fafsa.editprocessor.engine.ValidationReport;

@RestController
@RequestMapping("/api/v1/applications")
public class ValidationController {

    private final RuleEngine ruleEngine;
    private final BatchProperties batchProperties;

    public ValidationController(RuleEngine ruleEngine, BatchProperties batchProperties) {
        this.ruleEngine = ruleEngine;
        this.batchProperties = batchProperties;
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

    /**
     * Evaluates a batch of applications sequentially, in request order. The whole batch is
     * rejected with 400 if it is empty, exceeds the configured maximum size, or contains a
     * null element.
     */
    @PostMapping(path = "/validate/batch", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public BatchValidationReport validateBatch(@RequestBody List<FafsaApplication> applications) {
        requireValidBatch(applications);

        List<BatchItemResult> results = new ArrayList<>(applications.size());
        Map<ApplicationStatus, Long> statusCounts = new EnumMap<>(ApplicationStatus.class);
        for (int index = 0; index < applications.size(); index++) {
            ValidationReport report = ruleEngine.evaluate(applications.get(index));
            results.add(new BatchItemResult(index, report));
            statusCounts.merge(report.status(), 1L, Long::sum);
        }
        return new BatchValidationReport(results.size(), statusCounts, results);
    }

    private void requireValidBatch(List<FafsaApplication> applications) {
        if (applications.isEmpty()) {
            throw new InvalidBatchException("Batch must contain at least one application");
        }
        int maxSize = batchProperties.maxSize();
        if (applications.size() > maxSize) {
            throw new InvalidBatchException("Batch exceeds maximum size of " + maxSize);
        }
        for (int index = 0; index < applications.size(); index++) {
            if (applications.get(index) == null) {
                throw new InvalidBatchException("Batch contains a null application at index " + index);
            }
        }
    }
}
