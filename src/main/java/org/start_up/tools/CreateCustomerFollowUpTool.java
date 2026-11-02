package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.services.FollowUpService;

public class CreateCustomerFollowUpTool implements Tool{

    private final FollowUpService followUpService;

    public CreateCustomerFollowUpTool(FollowUpService followUpService) {
        this.followUpService = followUpService;
    }

    @Override
    public String getName() {
        return "create_customer_follow_up";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return CreateCustomerFollowUpArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        CreateCustomerFollowUpArgs args= functionCall.arguments(CreateCustomerFollowUpArgs.class);

        return followUpService.createFollowUpForCustomer(args.customerId);
    }

    @Override
    public boolean requiresApproval(){
        return true;
    }
}
