package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.services.FollowUpService;

public class RetryFollowUpCreationTool implements Tool{

    private final FollowUpService followUpService;

    public RetryFollowUpCreationTool(FollowUpService followUpService) {
        this.followUpService = followUpService;
    }

    @Override
    public String getName() {
        return "retry_follow_up_creation";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return RetryFollowUpCreationArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        RetryFollowUpCreationArgs args = functionCall.arguments(RetryFollowUpCreationArgs.class);
        return followUpService.retryFollowUpCreation(args.idempotencyKey)
                ;
    }

    @Override
    public boolean requiresApproval() {
        return true;
    }
}
