package org.start_up.model;

public record ManualFollowUpRequest(
        long customerId,
        String reason,
        AttentionSeverity severity,
        RecommenedAction recommenedAction
) {
}
