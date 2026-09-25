package org.start_up.services;

import org.start_up.model.AuditFinding;
import org.start_up.model.Customer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AuditService {

    private final CustomerService customerService;

    public AuditService(CustomerService customerService) {
        this.customerService = customerService;
    }

    public AuditFinding auditCustomer(int customerId){

        Optional<Customer> customerOptional= customerService.getCustomer(customerId);
        if (customerOptional.isEmpty()){
            return new AuditFinding(
                    customerId,
                    false,
                    List.of("Customer was not found")
            );
        }

        Customer customer= customerOptional.get();
        List<String> issues= new ArrayList<>();

        if (customer.email() == null || customer.email().isBlank()){
            issues.add("Customer email is missing.");
        }
        if (customer.status() == null){
            issues.add("Customer status is missing.");
        }

        return new AuditFinding(
                customerId,
                issues.isEmpty(),
                issues
        );
    }
}
