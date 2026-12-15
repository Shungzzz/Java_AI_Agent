package org.start_up.tools;

import org.start_up.approval.ManualFollowUpInputProvider;
import org.start_up.client.CustomerApiClient;
import org.start_up.client.FollowUpApiClient;
import org.start_up.services.AuditService;
import org.start_up.services.CustomerService;
import org.start_up.services.FollowUpService;

public final class ToolRegistryFactory {

    private ToolRegistryFactory(){}

    public static ToolRegistry create(
            CustomerApiClient customerApiClient,
            FollowUpApiClient followUpApiClient,
            ManualFollowUpInputProvider inputProvider){

        ToolRegistry registry =new ToolRegistry();

        CustomerService customerService = new CustomerService(customerApiClient);

        AuditService auditService = new AuditService(customerApiClient);

        FollowUpService followUpService =
                new FollowUpService(
                        followUpApiClient,
                        auditService,
                        customerApiClient
                );

        registry.register(new CalculatorTool());
        registry.register(new CurrentDateTool());
        registry.register(new CustomerLookupTool(customerApiClient));
        registry.register(new CustomerAuditTool(auditService));
        registry.register(new CustomerSearchTool(customerApiClient));
        registry.register(new CustomerBatchAuditTool(auditService));
        registry.register(new AuditCustomersByCriterionTool(auditService));
        registry.register(new CustomerStatusSummaryTool(customerService));
        registry.register(new CustomersRequiringAttentionTool(auditService));
        registry.register(new CreateCustomerFollowUpTool(followUpService));
        registry.register(new CreateManualCustomerFollowUpTool(followUpService, inputProvider));
        registry.register(new FollowUpTaskTool(followUpService));
        registry.register(new FollowUpLookupTool(followUpService));
        registry.register(new UpdateFollowUpStatusTool(followUpService));
        registry.register(new RetryFollowUpCreationTool(followUpService));

        return registry;
    }
}
