package org.start_up.model;

public record FollowUpTask(
        int taskId,
        Long customerId,
        String reason,
        AttentionSeverity severity,
        RecommenedAction recommenedAction,
        FollowUpStatus status
) {
}
