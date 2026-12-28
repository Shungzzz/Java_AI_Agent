package org.start_up.model;

import java.time.LocalDateTime;

public record FollowUpTask(
        Integer taskId,
        Long customerId,
        String reason,
        String severity,
        String recommendedAction,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
