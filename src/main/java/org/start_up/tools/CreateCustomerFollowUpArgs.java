package org.start_up.tools;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("create_customer_follow_up")
@JsonClassDescription("Creates an operational follow-up task for a customer.")
public class CreateCustomerFollowUpArgs {

    public int customerId;
    public String reason;
    public String severity;
    public String recommendedAction;
}
