package org.start_up.tools;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("follow_up_tasks")
@JsonClassDescription("Returns previously created customer follow-up tasks.")
public class FollowUpTasksArgs {

    @JsonPropertyDescription(
            "Optional task status such as PENDING, "
                    + "IN_PROGRESS, COMPLETED or CANCELLED. "
                    + "Leave blank to return all retrieved tasks."
    )
    public String status;
}
