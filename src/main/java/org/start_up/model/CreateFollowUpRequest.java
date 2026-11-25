package org.start_up.model;

public record CreateFollowUpRequest(
        Long customerId,
        String reason,
        String severity,
        String recommendedAction
) {
}
