package org.start_up.tools;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("audit_customers_by_criteria")
@JsonClassDescription(
        "Finds customers using search criteria and audits all matching customers."
)
public class AuditCustomersByCriteriaArgs {

    @JsonPropertyDescription("Customer status such as ACTIVE, INACTIVE or PENDING"
    + "Leave null if status should not be used."
    )
    public String status;

    @JsonPropertyDescription("Customer email address to search for."
    + "Leave null if email shoulld not be used."
    )
    public String email;
}
