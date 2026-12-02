package com.fafsa.editprocessor.domain;

import java.math.BigDecimal;

public record Income(BigDecimal studentIncome, BigDecimal parentIncome, BigDecimal spouseIncome) {
}
