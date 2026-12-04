package org.start_up.services;

import org.start_up.client.CustomerApiClient;
import org.start_up.client.FollowUpApiClient;
import org.start_up.model.*;

import java.util.List;
import java.util.Locale;

public class FollowUpService {

    private final FollowUpApiClient followUpApiClient;
    private final AuditService auditService;
    private final CustomerApiClient customerApiClient;

    public FollowUpService(FollowUpApiClient followUpApiClient, AuditService auditService, CustomerApiClient customerApiClient) {
        this.followUpApiClient = followUpApiClient;
        this.customerApiClient = customerApiClient;
        this.auditService = auditService;
    }

    public FollowUpCreationResult createFollowUpForCustomer(long customerId){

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

        if (request.recommendedAction() == null){
            throw new IllegalArgumentException("Recommended action is required.");
        }

        customerApiClient.findById(request.customerId())
                        .orElseThrow(()->
                                new IllegalArgumentException(
                                        "Customer not found: "
                                        + request.customerId()
                                ));

        CreateFollowUpRequest apiRequest=
                new CreateFollowUpRequest(
                        request.customerId(),
                        request.reason(),
                        request.severity().name(),
                        mapRecommendedAction(
                                (RecommendedAction) request.recommendedAction())
                );

        FollowUpTask task= followUpApiClient.createFollowUp(apiRequest);

        return new FollowUpCreationResult(
                true,
                task,
                "Manual follow-up created successfully."
        );
    }

    public FollowUpTask createFollowUp(CustomerAttentionItem attentionItem){

        CreateFollowUpRequest request=
                new CreateFollowUpRequest(
                        attentionItem.customer().customerId(),
                        String.join(";", attentionItem.reasons()),
                        attentionItem.severity().name(),
                        mapRecommendedAction(
                                attentionItem.recommendedAction()
                        )
                );

        return followUpApiClient.createFollowUp(request);
    }

    public FollowUpTask retryFollowUpCreation(String idempotencyKey){

        if (idempotencyKey ==null || idempotencyKey.isBlank()){

            throw new IllegalArgumentException("Idempotency key is required.");
        }

        return followUpApiClient.retryFollowUpCreation(idempotencyKey.trim());
    }

    public FollowUpTask updateFollowUpStatus(
            Integer taskId,
            String status){

        if (taskId <= 0){

            throw new IllegalArgumentException("Task ID must be positive.");
        }

        if (status == null || status.isBlank()){

            throw new IllegalArgumentException("Status is required.");
        }

        FollowUpStatus newStatus = FollowUpStatus.valueOf(
                status.trim().toUpperCase(Locale.ROOT)
        );

        UpdateFollowUpStatusRequest request =
                new UpdateFollowUpStatusRequest(newStatus.name());

        return followUpApiClient.updateFollowUpStatus(
                taskId,
                request
        );
    }

    public FollowUpTask getFollowUpTask(Integer taskId){

        if (taskId <= 0){

            throw new IllegalArgumentException("Task ID must be positive.");
        }

        return followUpApiClient.getFollowUpTask(taskId);
    }

    public List<FollowUpTask> getFollowUpTasks(String status){

        List<FollowUpTask> tasks= followUpApiClient.getFollowUpTasks();

        if (status == null || status.isBlank()){
            return tasks;
        }

        return tasks.stream()
                .filter(task ->
                        status.trim().equalsIgnoreCase(
                                task.status()))
                .toList();
    }

    private String mapRecommendedAction(RecommendedAction recommendedAction) {

        return switch (recommendedAction){
            case MONITOR -> "MONITOR";
            case FOLLOW_UP -> "CONTACT_CUSTOMER";
            case MANUAL_REVIEW -> "MANUAL_REVIEW";
        };
    }
}
