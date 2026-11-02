package org.start_up.services;

import org.start_up.model.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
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

        return auditCustomer(customerOptional.get());
    }

    public AuditFinding auditCustomer(Customer customer){

        List<String> issues= new ArrayList<>();

        if (customer.email() == null || customer.email().isBlank()){
            issues.add("Customer email is missing.");
        }
        if (customer.status() == null){
            issues.add("Customer status is missing.");
        }

        return  new AuditFinding(
                customer.customerId(),
                issues.isEmpty(),
                issues
        );
    }

    public CustomerBatchAuditResult auditCustomerObjects(List<Customer> customers){

        if (customers == null || customers.isEmpty()){
            return new CustomerBatchAuditResult(
                    0,
                    0,
                    0,
                    List.of()
            );
        }

        if(customers.size() > 100){
            throw new IllegalArgumentException(
                    "A maximum of 100 customers " +
                    "can be audited at once"
            );
        }

        List<AuditFinding> findings= customers.stream()
                                            .map(this::auditCustomer)
                                            .toList();

        int passedCount= (int) findings.stream()
                                    .filter(AuditFinding::passed)
                                    .count();

        int failedCount= findings.size() - passedCount;

        return new CustomerBatchAuditResult(
                findings.size(),
                passedCount,
                failedCount,
                findings
        );
    }

    public CustomerBatchAuditResult auditCustomers(List<Integer> customerIds){

        if (customerIds == null || customerIds.isEmpty()){
            return new CustomerBatchAuditResult(
                    0,
                    0,
                    0,
                    List.of()
            );
        }

        if(customerIds.size() > 100){
            throw new IllegalArgumentException(
                    "A maximum of 100 customers " +
                            "can be audited at once"
            );
        }

        List<AuditFinding> findings= customerIds.stream()
                .filter(Objects::nonNull)
                .map(this::auditCustomer)
                .toList();

        int passedCount= (int) findings.stream()
                .filter(AuditFinding::passed)
                .count();

        int failedCount= findings.size() - passedCount;

        return new CustomerBatchAuditResult(
                findings.size(),
                passedCount,
                failedCount,
                findings
        );
    }

    public CustomerCriteriaAuditResult auditCustomerByCriteria(String status, String email){

        boolean noStatus= status == null || status.isBlank();
        boolean noEmail= email ==null || email.isBlank();

        if (noStatus && noEmail){
            throw new IllegalArgumentException("At least one customer search criterion is required.");
        }

        List<Customer> customers= customerService.searchCustomers(status, email);

        if (customers.isEmpty()){
            CustomerBatchAuditResult emptyResult=
                    new CustomerBatchAuditResult(
                            0,
                            0,
                            0,
                            List.of()
                    );

            return new CustomerCriteriaAuditResult(
                    status,
                    email,
                    0,
                    emptyResult
            );
        }

        CustomerBatchAuditResult auditResult= auditCustomerObjects(customers);

        return new CustomerCriteriaAuditResult(
                status,
                email,
                customers.size(),
                auditResult
        );
    }

    public CustomerAttentionItem getAttentionItem(int customerId){

        Customer customer= customerService.getCustomer(customerId)
                                        .orElseThrow(()->
                                                new IllegalArgumentException("Customer not found: " + customerId));

        return evaluateAttention(customer, 90);
    }

    public CustomerAttentionItem evaluateAttention(Customer customer, int staleAfterDays){

        List<String> reasons= new ArrayList<>();

        AttentionSeverity severity= AttentionSeverity.LOW;

        if (customer.email() == null || customer.email().isBlank()){
            reasons.add("Customer email is missing");
            severity= maxSeverity(severity, AttentionSeverity.MEDIUM);
        }
        if (customer.status() == null || customer.status().isBlank()){
            reasons.add("Customer status is missing");
            severity= maxSeverity(severity, AttentionSeverity.HIGH);
        }
        if (customer.updatedAt() != null ){
            long daysSinceUpdate= ChronoUnit.DAYS.between(
                    customer.updatedAt().toLocalDate(),
                    LocalDate.now()
            );

            if (daysSinceUpdate > 180){
                reasons.add("Customer record has not been updated in over 180 days.");
                severity= maxSeverity(severity, AttentionSeverity.HIGH);
            } else if (daysSinceUpdate > staleAfterDays) {
                reasons.add("Customer record is stale.");
                severity= maxSeverity(severity, AttentionSeverity.MEDIUM);
            }

        }

        RecommenedAction recommenedAction= recommendedActionFor(severity);

        return new CustomerAttentionItem(customer, severity, recommenedAction, reasons);
    }

    private AttentionSeverity maxSeverity(AttentionSeverity current, AttentionSeverity candidate) {

        if (candidate.ordinal() > current.ordinal()){
            return candidate;
        }

        return current;
    }

    public CustomersRequiringAttentionResults customersRequiringAttention(int staleAfterDays, String severityFilter){

        if (staleAfterDays <= 0){
            throw new IllegalArgumentException("staleAfterDays must be greater than zero.");
        }

        List<Customer> customers= customerService.getCustomersRequiringAttention(staleAfterDays);
        List<CustomerAttentionItem> attentionItems= customers.stream()
                                                            .map( customer -> evaluateAttention(customer,staleAfterDays))
                                                            .filter(item -> !item.reasons().isEmpty())
                                                            .toList();

        if (severityFilter != null && !severityFilter.isBlank()){
            AttentionSeverity requestedSeverity;

            try {
                requestedSeverity= AttentionSeverity.valueOf(severityFilter.trim().toUpperCase());
            }catch (IllegalArgumentException e){
                throw new IllegalArgumentException("Invalid severity: " + severityFilter +". Expected LOW, MEDIUM or HIGH");
            }

            attentionItems= attentionItems.stream()
                                    .filter(item -> item.severity() == requestedSeverity)
                                    .toList();
        }
        return new CustomersRequiringAttentionResults(attentionItems.size(), attentionItems);
    }

    private RecommenedAction recommendedActionFor(AttentionSeverity severity){

        return switch (severity){
            case HIGH -> RecommenedAction.MANUAL_REVIEW;
            case MEDIUM -> RecommenedAction.FOLLOW_UP;
            case LOW -> RecommenedAction.MONITOR;
        };
    }
}
