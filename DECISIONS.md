# Design Decisions

## Overview

_TBD_

## 1. Rule Representation

_TBD_

## 2. Rule Priority & Ordering

_TBD_

## 3. Error Handling

_TBD_

## 4. Rule Conflicts

_TBD_

## 5. Severity Levels

_TBD_

## 6. Extensibility

_TBD_

## 7. Performance

_TBD_

## 8. Assumptions

| Area | Assumption | Rationale |
|------|------------|-----------|
| State codes | 50 states + DC + U.S. territories (AS, GU, MP, PR, VI); case-insensitive; list is configurable | Territory residents are eligible FAFSA applicants |
| Age | Calculated as of the evaluation date via an injectable Clock (UTC) | Spec gives no reference date; Clock keeps tests deterministic |
| SSN | Accept exactly 9 digits or the 123-45-6789 format; reject anything else | Spec requires 9 digits; dashed format is common user input |
| Income | 0 is valid; null means missing; non-negative check applies to all income fields | Zero income is a legitimate value |
| Spouse info | First name, last name, and SSN required when married | Spec lists spouse info as name and SSN |
| Household | numberInHousehold ≥ 1; numberInCollege ≥ 0 and ≤ numberInHousehold | The applicant is part of the household |
| Status values | dependencyStatus ∈ {dependent, independent}, maritalStatus ∈ {single, married}, case-insensitive; anything else is rejected | Unrecognized values would otherwise silently bypass conditional rules |
| Missing data | Each rule reports missing data it needs as a violation | Keeps every check visible in the per-rule results |
| Married + dependent | Flagged as WARNING, not REJECT | Marriage confers independence under FAFSA rules; keeps the spec's 7 expected rejects unchanged |

## 9. Production Considerations

_TBD_

## 10. What I Didn't Do (and Why)

_TBD_

## 11. What I'd Do Next

_TBD_

## 12. AI Usage

_TBD_

## 13. Testing Strategy

_TBD_
