package org.start_up.tools;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("customers_requiring_attention")
@JsonClassDescription("Finds customers requiring operational attention because of missing data, stale records or audit failures.")
public class CustomersRequiringAttentionArgs {

    @JsonPropertyDescription("Number of days after which a customer record is considered stale.")
    public int staleAfterDays;

    @JsonPropertyDescription("Optional sererity filter: LOW, MEDIUM, HIGH. Leave null to return all severities.")
    public String severity;
}
