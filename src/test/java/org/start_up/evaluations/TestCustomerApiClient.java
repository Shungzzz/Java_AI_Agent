package org.start_up.evaluations;

import org.start_up.client.CustomerApiClient;

public class TestCustomerApiClient {

    public static void main(String[] args){

        String serviceUrl= System.getenv().getOrDefault(
                "CUSTOMER_SERVICE_URL",
                "http://localhost:8081"
        );

        CustomerApiClient client= new CustomerApiClient(serviceUrl);

        client.findById(3)
                .ifPresentOrElse(
                        System.out::println,
                        ()-> System.out.println("Customer not found")
                );
    }
}
