package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.services.AuditService;

public class CustomerAuditTool implements Tool{

    private final AuditService auditService;

    public CustomerAuditTool(AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    public String getName() {
        return "customer_audit";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return CustomerAuditArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        CustomerAuditArgs args= functionCall.arguments(CustomerAuditArgs.class);

        return auditService.auditCustomer(args.customerId);
    }
}
