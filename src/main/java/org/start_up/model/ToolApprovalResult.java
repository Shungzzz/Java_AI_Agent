package org.start_up.model;

public record ToolApprovalResult(
        boolean approved,
        String toolName,
        String message
) {
}
