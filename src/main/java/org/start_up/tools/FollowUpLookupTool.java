package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.services.FollowUpService;

public class FollowUpLookupTool implements Tool{

    private final FollowUpService followUpService;

    public FollowUpLookupTool(FollowUpService followUpService) {
        this.followUpService = followUpService;
    }

    @Override
    public String getName() {
        return "follow_up_lookup";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return FollowUpLookupArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        FollowUpLookupArgs args = functionCall.arguments(FollowUpLookupArgs.class);

        return followUpService.getFollowUpTask(args.taskId);
    }
}
