package org.start_up.services;

import org.start_up.model.Customer;
import org.start_up.model.CustomerStatusSummary;
import org.start_up.repository.CustomerRepository;

import java.util.List;
import java.util.Optional;
public class CustomerService {

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    public Optional<Customer> getCustomer(long customerId){
        return repository.findById(customerId);
    }

    public List<Customer> searchCustomers(String status, String email){
        return repository.search(status,email);
    }

    public List<CustomerStatusSummary> getCustomerStatusSummary(){ return repository.getSummaryStatus();}

    public List<Customer> getCustomersRequiringAttention(int staleAfterDays){ return repository.findRequiringAttention(staleAfterDays);}
}
