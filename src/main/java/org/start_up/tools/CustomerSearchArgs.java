package org.start_up.tools;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("customer_search")
@JsonClassDescription("""
    Search, find, list, or retrieve customers
    by status, email address, or email domain.

    Supports partial email matching.

    Use this tool when the user wants to retrieve
    customer records without performing an audit.
    """)
public class CustomerSearchArgs {

    @JsonPropertyDescription("""
        Customer status, such as ACTIVE or INACTIVE.
        Use an empty string if no status filter is needed.
        """)
    public String status;
    @JsonPropertyDescription("""
        Full or partial email address or email domain.
        For example: example.com, gmail.com, or john.
        Use an empty string if no email filter is needed.
        """)
    public String email;
}
