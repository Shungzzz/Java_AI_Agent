package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.services.AuditService;

public class CustomersRequiringAttentionTool implements Tool {

    private final AuditService auditService;

    public CustomersRequiringAttentionTool(AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    public String getName() {
        return "customers_requiring_attention";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return CustomersRequiringAttentionArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        CustomersRequiringAttentionArgs args= functionCall.arguments(CustomersRequiringAttentionArgs.class);

        return auditService.customersRequiringAttention(args.staleAfterDays, args.severity);
    }
}
