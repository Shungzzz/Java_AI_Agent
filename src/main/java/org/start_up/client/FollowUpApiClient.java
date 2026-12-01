package org.start_up.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.start_up.exception.ApiHttpException;
import org.start_up.model.CreateFollowUpRequest;
import org.start_up.model.FollowUpTask;
import org.start_up.model.UpdateFollowUpStatusRequest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

public class FollowUpApiClient {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public FollowUpApiClient(String baseUrl) {

        this.baseUrl = baseUrl.replaceAll("/+$","");

        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public FollowUpTask createFollowUp(CreateFollowUpRequest followUpRequest){

        try {

            String requestBody= objectMapper.writeValueAsString(followUpRequest);

            HttpRequest request= HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/follow-ups"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type","application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            String responseBody = sendRequest(request);

            return objectMapper.readValue(
                    responseBody,
                    FollowUpTask.class
            );
        } catch (JsonProcessingException e){

            throw new IllegalStateException(
                    "Unable to serialize or deserialize follow-up data",
                    e
            );
        }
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
}
