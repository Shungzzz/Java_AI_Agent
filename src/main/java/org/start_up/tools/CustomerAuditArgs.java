package org.start_up.tools;


import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("customer_audit")
@JsonClassDescription("Audits a customer record for business issues.")
public class CustomerAuditArgs {

    @JsonPropertyDescription("Customer ID to audit.")
    public long customerId;
}
