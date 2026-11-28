package org.start_up.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.start_up.model.Customer;
import org.start_up.model.CustomerStatusSummary;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.StringJoiner;

public class CustomerApiClient {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public CustomerApiClient(String baseUrl) {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        this.baseUrl = baseUrl.replaceAll("/+$","");
    }

    public Optional<Customer> findById(long customerId){

        if (customerId <=0){
            throw new IllegalArgumentException("Customer ID must be positive");
        }

        String url= baseUrl + "/customers/" + customerId;

        HttpRequest request= HttpRequest.newBuilder().uri(URI.create(url))
                .timeout(Duration.ofSeconds(10)).header("Accept","application/json")
                .GET().build();

        HttpResponse<String> response;

        try {
           response=
                    httpClient.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );
        }catch (IOException e){
            throw new IllegalStateException(
                    "Customer Service is unavailable", e
            );
        }catch (InterruptedException e){
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Customer request interrupted",e
            );
        }

        if (response.statusCode() == 404){
            return Optional.empty();
        }

        if (response.statusCode() != 200){
            throw new IllegalStateException(
                    "Customer Service returned HTTP "
                            + response.statusCode()
            );
        }

        try {
            Customer customer= objectMapper.readValue(
                    response.body(), Customer.class
            );

            return Optional.of(customer);
        }catch (JsonProcessingException e){
            throw new IllegalStateException("Invalid customer response", e);
        }
    }

    public List<Customer> searchCustomers(String status, String email){

        StringJoiner parameters= new StringJoiner("&");

        if (status != null && !status.isBlank()){
            parameters.add("status=" + URLEncoder.encode(
                    status.trim(), StandardCharsets.UTF_8));
        }

        if (email != null && !email.isBlank()){
            parameters.add("email=" + URLEncoder.encode(
                    email.trim(), StandardCharsets.UTF_8));
        }

        String endpoint = "/customers";

        if (parameters.length() > 0){
            endpoint += "?" + parameters;
        }

        return get(endpoint, new TypeReference<>() {});
    }

    public List<Customer> getCustomersRequiringAttention(int staleAfterDays) {

        if (staleAfterDays <= 0){
            throw new IllegalArgumentException("staleAfterDays msut be positive");
        }

        String endpoint= "/customers/attention-candidates"
                        + "?staleAfterDays=" + staleAfterDays;

        return get(endpoint, new TypeReference<>() {});
    }

    public List<CustomerStatusSummary> getCustomerStatusSummary(){

        return get(
                "/customers/status-summary",
                new TypeReference<>() {}
        );
    }

    private <T> T get(String endpoint, TypeReference<T> responseType){

        HttpRequest request= HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + endpoint))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json")
                .GET()
                .build();

        try{

            HttpResponse<String> response =
                    httpClient.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            if (response.statusCode() != 200){

                throw new IllegalStateException(
                        "Customer Service returned HTTP "
                        + response.statusCode()
                );
            }

            return objectMapper.readValue(
                    response.body(),
                    responseType
            );
        } catch (JsonProcessingException e){
            throw new IllegalStateException(
                    "Invalid Customer Service response",
                    e
            );
        } catch (IOException e){
            throw new IllegalStateException(
                    "Unable to reach Customer Service",
                    e
            );
        } catch (InterruptedException e){
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Customer Service request interrupted",
                    e
            );
        }
    }
}
