package org.start_up.model;

public record FollowUpTask(
        int taskId,
        int customerId,
        String reason,
        AttentionSeverity severity,
        RecommenedAction recommenedAction,
        FollowUpStatus status
) {
}
