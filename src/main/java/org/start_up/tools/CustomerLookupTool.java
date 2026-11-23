package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.client.CustomerApiClient;
import org.start_up.model.CustomerLookupResult;

public class CustomerLookupTool implements Tool{

    private final CustomerApiClient customerApiClient;

    public CustomerLookupTool(CustomerApiClient customerApiClient) {
        this.customerApiClient = customerApiClient;
    }

    @Override
    public String getName() {
        return "customer_lookup";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return CustomerLookupArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        CustomerLookupArgs args= functionCall.arguments(CustomerLookupArgs.class);

        return customerApiClient.findById(args.customerId)
                         .map(customer ->
                                 new CustomerLookupResult(
                                         true,
                                                customer
                                 )
                         )
                         .orElseGet(()->
                                 new CustomerLookupResult(
                                         false,
                                         null
                                 )
                         );
    }
}
