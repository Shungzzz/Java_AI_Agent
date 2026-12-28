package org.start_up.tools;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("retry_follow_up_creation")
@JsonClassDescription(
        "Retries an unresolved follow-up creation using "
        +"its original idempotency key and payload. "
        +"Requries explicit user approval."
)
public class RetryFollowUpCreationArgs {

    @JsonPropertyDescription(
            "The idempotency key from the unresolved "
            +"follow-up creation opertaion. Never invent a key."
    )
    public String idempotencyKey;
}
