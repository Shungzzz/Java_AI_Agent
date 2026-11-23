package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.client.CustomerApiClient;
import org.start_up.model.Customer;
import org.start_up.model.CustomerSearchResult;

import java.util.List;

public class CustomerSearchTool implements Tool{

    private final CustomerApiClient customerApiClient;

    public CustomerSearchTool(CustomerApiClient customerApiClient) {
        this.customerApiClient = customerApiClient;
    }

    @Override
    public String getName() {
        return "customer_search";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return CustomerSearchArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        CustomerSearchArgs args= functionCall.arguments(CustomerSearchArgs.class);

        boolean noEmail= args.email == null || args.email.isBlank();
        boolean noStatus= args.status == null || args.status.isBlank();

        if (noStatus && noEmail){
            throw new IllegalArgumentException("Customer search requires "
                                +"at least one search criterion.");
        }

        List<Customer> customers= customerApiClient.searchCustomers(args.status, args.email);

        return new CustomerSearchResult(
                !customers.isEmpty(),
                customers.size(),
                customers
        );
    }
}
