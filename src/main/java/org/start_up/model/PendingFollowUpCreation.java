package org.start_up.model;

public record PendingFollowUpCreation(
        String idempotencyKey,
        CreateFollowUpRequest request
) {
}
