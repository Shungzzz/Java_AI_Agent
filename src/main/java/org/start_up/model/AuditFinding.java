package org.start_up.model;

import java.util.List;

public record AuditFinding(
    Long customerId,
    boolean passed,
    List<String> issues
){}

