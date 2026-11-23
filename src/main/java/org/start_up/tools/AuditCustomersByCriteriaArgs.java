package org.start_up.tools;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("audit_customers_by_criteria")
@JsonClassDescription("""
      Performs an audit of customers matching
      the supplied search criteria.
  
      Identifies missing information, invalid records,
      and other customer data quality issues.
  
      Only use when the user requests an audit,
      validation, or data quality assessment.
  
      Do not use for ordinary customer searches.
      """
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
