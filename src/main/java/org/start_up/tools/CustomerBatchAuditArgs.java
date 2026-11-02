package org.start_up.tools;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

import java.util.List;

@JsonTypeName("customer_batch_audit")
@JsonClassDescription("Audits multiple customers in a single operation")
public class CustomerBatchAuditArgs {

    @JsonPropertyDescription("Customer IDs that should be audited.")
    public List<Integer> cusomterIds;

}
