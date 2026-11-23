package org.start_up.tools;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("create_manual_customer_follow_up")
@JsonClassDescription(
        "Starts a manually specified follow-up for a customer. "
        +"The human user must provide the reason, severity, "
        +"and recommended action before it can be created."
)
public class CreateManualCustomerFollowUpArgs {

    @JsonPropertyDescription("The customer ID for the follow-up.")
    public long customerId;
}
