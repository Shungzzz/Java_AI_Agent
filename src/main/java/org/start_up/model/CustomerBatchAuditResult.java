package org.start_up.model;

import java.util.List;

public record CustomerBatchAuditResult (
        int requestedCount,
        int passedCount,
        int failedCount,
        List<AuditFinding> findings
){
}
