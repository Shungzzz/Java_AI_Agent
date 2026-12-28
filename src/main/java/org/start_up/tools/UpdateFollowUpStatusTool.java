package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.services.FollowUpService;

public class UpdateFollowUpStatusTool implements Tool {

    private final FollowUpService followUpService;

    public UpdateFollowUpStatusTool(FollowUpService followUpService) {
        this.followUpService = followUpService;
    }

    @Override
    public String getName(){
        return "update_follow_up_status";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return UpdateFollowUpStatusArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        UpdateFollowUpStatusArgs args =
                functionCall.arguments(UpdateFollowUpStatusArgs.class);

        return followUpService.updateFollowUpStatus(args.taskId, args.status);
    }

    @Override
    public boolean requiresApproval() {
        return true;
    }
}
