package org.start_up.model;

import java.time.LocalDateTime;

public record Customer (
        Long customerId,
        String firstName,
        String lastName,
        String email,
        String status,
        LocalDateTime updatedAt
){
}
