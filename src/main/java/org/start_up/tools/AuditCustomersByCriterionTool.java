package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import org.start_up.services.AuditService;

public class AuditCustomersByCriterionTool implements Tool{

    private final AuditService auditService;

    public AuditCustomersByCriterionTool(AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    public String getName() {
        return "audit_customers_by_criteria";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return AuditCustomersByCriteriaArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        AuditCustomersByCriteriaArgs args= functionCall.arguments(AuditCustomersByCriteriaArgs.class);

        return auditService.auditCustomerByCriteria(
                args.status,
                args.email
        );
    }
}
