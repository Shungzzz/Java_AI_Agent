package org.start_up.services;

import org.start_up.model.CustomerAttentionItem;
import org.start_up.model.FollowUpCreationResult;
import org.start_up.model.FollowUpTask;
import org.start_up.repository.FollowUpRepository;

public class FollowUpService {

    private final FollowUpRepository repository;
    private final AuditService auditService;

    public FollowUpService(FollowUpRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    public FollowUpCreationResult createFollowUpForCustomer(int customerId){

        CustomerAttentionItem attentionItem= auditService.getAttentionItem(customerId);

        if (attentionItem.reasons() == null || attentionItem.reasons().isEmpty()){
            return new FollowUpCreationResult(false, null, "Customer " + customerId + " has no issues requiring follow-up.");
        }

        FollowUpTask task= createFollowUp(attentionItem);

        return new FollowUpCreationResult(
                true,
                task,
                "Follow-up created successfully."
        );
    }

    public FollowUpTask createFollowUp(CustomerAttentionItem attentionItem){

        return repository.create(
                attentionItem.customer().customerId(),
                String.join("; ", attentionItem.reasons()),
                attentionItem.severity(),
                attentionItem.recommendedAction());
    }
}
