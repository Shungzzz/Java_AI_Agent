package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.services.FollowUpService;

public class FollowUpTaskTool implements Tool{

    private final FollowUpService followUpService;

    public FollowUpTaskTool(FollowUpService followUpService) {
        this.followUpService = followUpService;
    }

    @Override
    public String getName() {
        return "follow_up_tasks";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return FollowUpTasksArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        FollowUpTasksArgs args= functionCall.arguments(FollowUpTasksArgs.class);

        return followUpService.getFollowUpTasks(args.status);
    }
}
