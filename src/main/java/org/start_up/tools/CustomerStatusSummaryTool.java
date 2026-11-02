package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.services.CustomerService;

public class CustomerStatusSummaryTool implements Tool{

    private final CustomerService customerService;

    public CustomerStatusSummaryTool(CustomerService customerService) {
        this.customerService = customerService;
    }

    @Override
    public String getName() {
        return "customer_status_summary";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return CustomerStatusSummaryArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        CustomerStatusSummaryArgs args= functionCall.arguments(CustomerStatusSummaryArgs.class);

        return customerService.getCustomerStatusSummary();
    }
}
