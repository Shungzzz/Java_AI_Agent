package org.start_up.tools;
import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("customer_lookup")
@JsonClassDescription("Looks up a customer by customer ID.")
public class CustomerLookupArgs {

    @JsonPropertyDescription("The unique numeric customer ID.")
    public int customerId;
}
