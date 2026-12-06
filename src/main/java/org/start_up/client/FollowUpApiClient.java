package org.start_up.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.start_up.exception.ApiHttpException;
import org.start_up.exception.PendingFollowUpException;
import org.start_up.model.CreateFollowUpRequest;
import org.start_up.model.FollowUpTask;
import org.start_up.model.PendingFollowUpCreation;
import org.start_up.model.UpdateFollowUpStatusRequest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

public class FollowUpApiClient {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private PendingFollowUpCreation pendingCreation;

    public FollowUpApiClient(String baseUrl) {

        this.baseUrl = baseUrl.replaceAll("/+$","");

        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public synchronized FollowUpTask createFollowUp(CreateFollowUpRequest followUpRequest){

        if (pendingCreation != null){
            throw new PendingFollowUpException(
                    pendingCreation.idempotencyKey(),
                    null
            );
        }

        String idempotencyKey = UUID.randomUUID().toString();

        pendingCreation= new PendingFollowUpCreation(idempotencyKey, followUpRequest);

        System.out.println("[FollowUpApiClient] Idempotency-Key: " + idempotencyKey);

        return sendPendingCreation(false);

    }

    public synchronized FollowUpTask retryFollowUpCreation(String idempotencyKey){

        if (pendingCreation == null){

            throw new IllegalArgumentException("No pending follow-up creation exists.");
        }

        if (!pendingCreation.idempotencyKey()
                .equalsIgnoreCase(idempotencyKey)){

            throw new IllegalArgumentException("The idempotency key does not match the pending operation.");
        }

        return sendPendingCreation(true);
    }

    public FollowUpTask getFollowUpTask(Integer taskId){

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/follow-ups/" + taskId))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json")
                .GET()
                .build();

        try {

            return objectMapper.readValue(
                    sendRequest(request),
                    FollowUpTask.class
            );
        } catch (JsonProcessingException e){

            throw new IllegalStateException(
                    "Invalid follow-up response",
                    e
            );
        }
    }

    public List<FollowUpTask> getFollowUpTasks(){

        HttpRequest request= HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/follow-ups"))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json")
                .GET()
                .build();

        try {

            String responseBody = sendRequest(request);

            return objectMapper.readValue(
                    responseBody,
                    new TypeReference<>() {}
            );
        } catch (JsonProcessingException e){

            throw new IllegalStateException(
                    "Invalid follow-up service response",
                    e
            );
        }
    }

    public FollowUpTask updateFollowUpStatus(
            Integer taskId,
            UpdateFollowUpStatusRequest statusRequest){

        try {

            String requestBody = objectMapper.writeValueAsString(statusRequest);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            baseUrl
                            + "/follow-ups/"
                            + taskId
                            + "/status"
                    ))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .method(
                            "PATCH",
                            HttpRequest.BodyPublishers.ofString(requestBody)
                    )
                    .build();

            String responseBody = sendRequest(request);

            return objectMapper.readValue(
                    responseBody,
                    FollowUpTask.class
            );

        } catch (JsonProcessingException e){

            throw new IllegalStateException(
                    "Unable to process follow-up status data.",
                    e
            );
        }
    }

    private String sendRequest(HttpRequest request) {

        try {

            HttpResponse<String> response= httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200
                        || response.statusCode() >=300){

                throw new ApiHttpException(
                        "Follow-Up Service",
                        response.statusCode()
                );
            }

            return response.body();

        } catch (IOException e){

            throw new IllegalStateException(
                    "Unable to complete Follow-Up Service request",
                    e
            );
        } catch (InterruptedException e){

            Thread.currentThread().interrupt();

            throw new IllegalStateException("Follow-Up Service request interrupted", e);
        }
    }

    private FollowUpTask postFollowUp(CreateFollowUpRequest followUpRequest,
                                      String idempotency){

        try {

            String requestBody= objectMapper.writeValueAsString(followUpRequest);

            HttpRequest request= HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/follow-ups"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type","application/json")
                    .header("Accept", "application/json")
                    .header("Idempotency-Key", idempotency)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            String responseBody = sendRequest(request);

            FollowUpTask task = objectMapper.readValue(
                    responseBody,
                    FollowUpTask.class
            );

            if (task == null
                    || task.taskId() == null
                    || task.taskId() <= 0){

                throw new IllegalStateException(
                        "Follow-up response did not contain a valid task ID."
                );
            }

            return task;

        } catch (JsonProcessingException e){

            throw new IllegalStateException(
                    "Unable to process follow-up data",
                    e
            );
        }
    }

    private FollowUpTask sendPendingCreation(boolean recoveryAttempt){

        PendingFollowUpCreation operation = pendingCreation;

        try {

            FollowUpTask task = postFollowUp(
                    operation.request(),
                    operation.idempotencyKey()
            );

            pendingCreation = null;

            return task;
        } catch (ApiHttpException e){

            boolean rejected =
                    e.getStatusCode() == 400
                    || e.getStatusCode() == 409;

            if (!recoveryAttempt && rejected){

                pendingCreation = null;

                throw e;
            }

            throw new PendingFollowUpException(operation.idempotencyKey(), e);

        } catch (RuntimeException e){

            throw new PendingFollowUpException(operation.idempotencyKey(), e);

        }
    }
}
