package org.start_up.model;

public record CustomerCriteriaAuditResult(
        String statusCriteria,
        String emailCriteria,
        int matchedCustomers,
        CustomerBatchAuditResult auditResult
) {
}
