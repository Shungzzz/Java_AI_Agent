package org.start_up.services;

import org.start_up.model.*;
import org.start_up.repository.FollowUpRepository;

import java.util.List;

public class FollowUpService {

    private final FollowUpRepository repository;
    private final AuditService auditService;

    private final CustomerService customerService;

    public FollowUpService(FollowUpRepository repository, AuditService auditService, CustomerService customerService) {
        this.repository = repository;
        this.auditService = auditService;
        this.customerService = customerService;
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

    public FollowUpCreationResult createManualFollowUp(ManualFollowUpRequest request){

        if (request.reason() == null || request.reason().isBlank()){
            throw new IllegalArgumentException("A follow-up reaosn is required.");
        }

        if (request.severity() ==null){
            throw new IllegalArgumentException("Severity is required");
        }

        if (request.recommenedAction() == null){
            throw new IllegalArgumentException("Recommended action is required.");
        }

        customerService.getCustomer(request.customerId())
                        .orElseThrow(()->
                                new IllegalArgumentException(
                                        "Customer not found: "
                                        + request.customerId()
                                ));

        FollowUpTask task= repository.create(
                request.customerId(),
                request.reason(),
                request.severity(),
                request.recommenedAction()
        );

        return new FollowUpCreationResult(
                true,
                task,
                "Manual follow-up created successfully."
        );
    }

    public FollowUpTask createFollowUp(CustomerAttentionItem attentionItem){

        return repository.create(
                attentionItem.customer().customerId(),
                String.join("; ", attentionItem.reasons()),
                attentionItem.severity(),
                attentionItem.recommendedAction());
    }

    public List<FollowUpTask> getFollowUpTasks(String status){

        if (status == null || status.isBlank()){
            return repository.findAll();
        }

        FollowUpStatus followUpStatus;

        try {
            followUpStatus= FollowUpStatus.valueOf(status.trim().toUpperCase());
        }catch (IllegalArgumentException e){
            throw new IllegalArgumentException(
                    "Invalid follow-up status: "
                    + status
                    +". Expected OPEN, "
                    +"IN_PROGRESS, COMPLETED or CANCELLED."
            );
        }

        return repository.findByStatus(followUpStatus);
    }
}
