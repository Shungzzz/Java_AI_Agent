package org.start_up.model;

public record CustomerLookupResult(
        boolean found,
        Customer customer
) { }
