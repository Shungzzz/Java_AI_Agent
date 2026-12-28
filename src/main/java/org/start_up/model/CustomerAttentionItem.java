package org.start_up.model;

import java.util.List;

public record CustomerAttentionItem(
        Customer customer,
        AttentionSeverity severity,
        RecommendedAction recommendedAction,
        List<String> reasons
) {
}
