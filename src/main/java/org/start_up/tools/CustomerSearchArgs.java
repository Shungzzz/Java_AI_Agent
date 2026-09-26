package org.start_up.tools;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("customer_search")
@JsonClassDescription("Searches for customers using criteria such as status or email.")
public class CustomerSearchArgs {

    @JsonPropertyDescription("Customer status to search for, such as ACTIVE, INACTIVE or PENDING. "
                            + "Leave null if status is not part of the search.")
    public String status;
    @JsonPropertyDescription("Customer email address to search for. "
                            + "Leave null if email is not part of the search")
    public String email;
}
