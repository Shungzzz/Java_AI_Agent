package org.start_up.tools;


import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("update_follow_up_status")
@JsonClassDescription(
        "Updates the status of an existing follow-up task. "
        + "Requires human approval."
)

public class UpdateFollowUpStatusArgs {

    @JsonPropertyDescription("The unique follow-up task ID, not the customer ID.")
    public Integer taskId;

    @JsonPropertyDescription("The request status: IN_PROGRESS, COMPLETED or CANCELLED.")
    public String status;
}
