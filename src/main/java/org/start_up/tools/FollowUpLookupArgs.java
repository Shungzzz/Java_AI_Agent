package org.start_up.tools;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("follow_up_lookup")
@JsonClassDescription("Retrieve an existing follow-up task by task ID.")
public class FollowUpLookupArgs {

    @JsonPropertyDescription("The unique follow-up task ID.")
    public Integer taskId;
}
