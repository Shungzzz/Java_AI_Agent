package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.services.AuditService;


public class CustomerBatchAuditTool implements Tool{

    private final AuditService auditService;

    public CustomerBatchAuditTool(AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    public String getName() {
        return "customer_batch_audit";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return CustomerBatchAuditArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        CustomerBatchAuditArgs args= functionCall.arguments(CustomerBatchAuditArgs.class);

        return auditService.auditCustomers(args.cusomterIds);
    }
}
