package org.start_up.model;

public record FollowUpCreationResult(
        boolean created,
        FollowUpTask followUpTask,
        String message
) {
}
