package org.start_up.tools;
import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.model.CustomerLookupResult;
import org.start_up.services.CustomerService;

public class CustomerLookupTool implements Tool{

    private final CustomerService customerService;

    public CustomerLookupTool(CustomerService customerService) {
        this.customerService = customerService;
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

        return customerService.getCustomer(args.customerId)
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
