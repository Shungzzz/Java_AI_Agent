package org.start_up.tools;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("customer_status_summary")
@JsonClassDescription("Returns a summary showing how many customers exist in each status.")
public class CustomerStatusSummaryArgs {

    @JsonPropertyDescription("Set to true to retrive customer counts grouped by status.")
    public boolean includeCounts;
}
