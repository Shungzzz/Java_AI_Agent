package org.start_up.model;

import java.util.List;

public record CustomersRequiringAttentionResults(
        int count,
        List<CustomerAttentionItem> customers
) {
}
