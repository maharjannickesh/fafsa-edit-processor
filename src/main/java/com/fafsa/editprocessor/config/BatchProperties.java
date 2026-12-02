package com.fafsa.editprocessor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Limits for batch validation.
 *
 * @param maxSize the largest number of applications accepted in one batch request
 */
@ConfigurationProperties(prefix = "edits.batch")
public record BatchProperties(@DefaultValue("500") int maxSize) {
}
