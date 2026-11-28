package org.start_up.services;

import org.start_up.client.CustomerApiClient;
import org.start_up.model.Customer;
import org.start_up.model.CustomerStatusSummary;

import java.util.List;
import java.util.Optional;
public class CustomerService {

    private final CustomerApiClient customerApiClient;

    public CustomerService(CustomerApiClient customerApiClient) {
        this.customerApiClient = customerApiClient;
    }

    public Optional<Customer> getCustomer(long customerId){
        return customerApiClient.findById(customerId);
    }

    public List<Customer> searchCustomers(String status, String email){
        return customerApiClient.searchCustomers(status,email);
    }

    public List<CustomerStatusSummary> getCustomerStatusSummary(){ return customerApiClient.getCustomerStatusSummary();}

    public List<Customer> getCustomersRequiringAttention(int staleAfterDays){ return customerApiClient.getCustomersRequiringAttention(staleAfterDays);}
}
