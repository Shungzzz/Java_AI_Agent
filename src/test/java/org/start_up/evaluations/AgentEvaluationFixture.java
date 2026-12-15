package org.start_up.evaluations;

import org.start_up.approval.ManualFollowUpInputProvider;
import org.start_up.client.CustomerApiClient;
import org.start_up.client.FollowUpApiClient;
import org.start_up.exception.ApiHttpException;
import org.start_up.model.*;
import org.start_up.tools.ToolRegistry;
import org.start_up.tools.ToolRegistryFactory;

import java.net.ConnectException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeoutException;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
public class AgentEvaluationFixture {

    static final String KEY = "550e8400-e29b-41d4-a716-446655440000";

    private static final LocalDateTime TIME =
            LocalDateTime.of(2026, 12, 6, 10, 0);
    private static final Set<String> WRITE_METHODS =
            Set.of(
                    "createFollowUp",
                    "updateFollowUpStatus",
                    "retryFollowUpCreation"
            );

    record Fixture(
            ToolRegistry registry,
            CustomerApiClient customerApiClient,
            FollowUpApiClient followUpClient
    ){

        List<String> backendWrites(){
            return mockingDetails(followUpClient)
                    .getInvocations()
                    .stream()
                    .map(i -> i.getMethod().getName())
                    .filter(WRITE_METHODS::contains)
                    .toList();
        }
    }

    static Fixture create(boolean serviceUnavailable){

        CustomerApiClient customers = mock(CustomerApiClient.class);
        FollowUpApiClient followUps = mock(FollowUpApiClient.class);

        List<Customer> customerData = List.of(

                new Customer(
                        3L,
                        "Avery",
                        "Morgan",
                        "avery@example.com",
                        "ACTIVE",
                        TIME
                ),

                new Customer(
                        4L,
                        "Jordan",
                        "Taylor",
                        "jordan@example.com",
                        "INACTIVE",
                        TIME
                )
        );

        Map<Integer, FollowUpTask> tasks = new LinkedHashMap<>();

        tasks.put(7, task(7, "IN_PROGRESS"));
        tasks.put(8, task(8, "PENDING"));
        tasks.put(9, task(9, "COMPLETED"));

        // Customer Lookup
        when(customers.findById(anyLong()))
                .thenAnswer(invocation -> {

                    if (serviceUnavailable){
                        throw unavailable();
                    }

                    long id = invocation.getArgument(0);

                    return customerData.stream()
                            .filter(c -> c.customerId() == id)
                            .findFirst();
                });

        // Customer search
        when(customers.searchCustomers(any(),any()))
                .thenAnswer(invocation -> {

                    if (serviceUnavailable){
                        throw unavailable();
                    }

                    String status = invocation.getArgument(0);
                    String email = invocation.getArgument(1);

                    return customerData.stream()
                            .filter(c ->
                                    status == null
                                    || status.isBlank()
                                    || c.status().equalsIgnoreCase(
                                            status.trim()
                                    )

                            )
                            .filter(c ->
                                    email == null
                                    || email.isBlank()
                                    || c.email().toLowerCase(Locale.ROOT)
                                            .contains(
                                                    email.trim()
                                                            .toLowerCase(Locale.ROOT)
                                            )
                            )
                            .toList();
                });

        // Follow-up Lookup
        when(followUps.getFollowUpTask(anyInt()))
                .thenAnswer(invocation -> {

                    int id = invocation.getArgument(0);

                    FollowUpTask task = tasks.get(id);

                    if(task == null){
                        throw new ApiHttpException(
                                "Follow-Up Service", 404
                        );
                    }

                    return task;
                });

        // Follow-up list
        when(followUps.getFollowUpTasks())
                .thenAnswer(invocation ->
                        new ArrayList<>(tasks.values())
                );

        // Follow-up status update
        when(followUps.updateFollowUpStatus(
                anyInt(),
                any(UpdateFollowUpStatusRequest.class)
        )).thenAnswer(invocation -> {

            int id = invocation.getArgument(0);

            UpdateFollowUpStatusRequest request = invocation.getArgument(1);

            FollowUpTask existing = tasks.get(id);

            if (existing == null){
                throw new ApiHttpException(
                        "Follow-Up Service", 404
                );
            }

            String next = request.status();

            boolean valid = switch (existing.status()){

                case "PENDING" ->
                    next.equals("IN_PROGRESS")
                            || next.equals("CANCELLED");

                case "IN_PROGRESS" ->
                    next.equals("COMPLETED")
                            || next.equals("CANCELLED");

                default -> false;
            };

            if (existing.status().equals(next)){
                return existing;
            }

            if (!valid){
                throw new ApiHttpException(
                        "Follow-Up Service", 409
                );
            }

            FollowUpTask updated = task(id,next);

            tasks.put(id, updated);

            return updated;
        });

        // New follow-up creation
        when(followUps.createFollowUp(
                any(CreateFollowUpRequest.class)
        )).thenAnswer(invocation -> {

            CreateFollowUpRequest request = invocation.getArgument(0);

            FollowUpTask created =
                    new FollowUpTask(
                            22,
                            request.customerId(),
                            request.reason(),
                            request.severity(),
                            request.recommendedAction(),
                            "PENDING",
                            TIME,
                            TIME
                    );

            tasks.put(22, created);

            return created;
        });

        //Simulated recovery of a pending operation
        when(followUps.retryFollowUpCreation(anyString()))
                .thenAnswer(invocation -> {

                    String key = invocation.getArgument(0);

                    if (!KEY.equalsIgnoreCase(key)){
                        throw new IllegalArgumentException(
                                "Unexpected idempotency key."
                        );
                    }

                    return task(22, "PENDING");
                });

        // Simulated human input for manual creation
        ManualFollowUpInputProvider inputProvider =
                customerId -> Optional.of(
                        new ManualFollowUpRequest(
                                customerId,
                                "Synthenic evaluation follow-up",
                                AttentionSeverity.MEDIUM,
                                RecommendedAction.FOLLOW_UP
                        )
                );

        ToolRegistry registry = ToolRegistryFactory.create(
                                        customers,
                                        followUps,
                                        inputProvider
        );

        return new Fixture(
                registry,
                customers,
                followUps
        );
    }

    private static FollowUpTask task(int id, String status){

        return new FollowUpTask(
                id,
                3L,
                "Synthetic follow-up",
                "MEDIUM",
                "CONTACT_CUSTOMER",
                status,
                TIME,
                TIME
        );
    }

    private static IllegalStateException unavailable(){

        return new IllegalStateException(
                "Simulated service failure",
                new ConnectException(
                        "Evaluation service unavailable"
                )
        );
    }
}
