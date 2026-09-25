package org.start_up.model;

public record Customer (
        Integer customerId,
        String firstName,
        String lastName,
        String email,
        String status
){
}
