package org.start_up.model;

import java.util.List;

public record CustomerSearchResult(
        boolean found,
        int count,
        List<Customer> customer
) {
}
