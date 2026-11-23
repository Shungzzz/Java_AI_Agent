package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.approval.ManualFollowUpInputProvider;
import org.start_up.model.FollowUpCreationResult;
import org.start_up.model.ManualFollowUpRequest;
import org.start_up.services.FollowUpService;

import java.util.Optional;

public class CreateManualCustomerFollowUpTool implements Tool{

    private final FollowUpService followUpService;
    private final ManualFollowUpInputProvider inputProvider;

    public CreateManualCustomerFollowUpTool(FollowUpService followUpService, ManualFollowUpInputProvider inputProvider) {
        this.followUpService = followUpService;
        this.inputProvider = inputProvider;
    }

    @Override
    public String getName() {
        return "create_manual_customer_follow_up";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return CreateManualCustomerFollowUpArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        CreateManualCustomerFollowUpArgs args = functionCall.arguments(CreateManualCustomerFollowUpArgs.class);

        Optional<ManualFollowUpRequest> request= inputProvider.collect(args.customerId);

        if (request.isEmpty()){
            return new FollowUpCreationResult(
                    false,
                    null,
                    "User cancelled manual follow-up creation."
            );
        }
        return followUpService.createManualFollowUp(request.get());
    }

    @Override
    public boolean requiresApproval() {
        return true;
    }
}
