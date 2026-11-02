package org.start_up;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import org.start_up.approval.ApprovalHandler;
import org.start_up.approval.ConsoleApprovalHandler;
import org.start_up.repository.CustomerRepository;
import org.start_up.repository.FollowUpRepository;
import org.start_up.services.AuditService;
import org.start_up.services.CustomerService;
import org.start_up.services.FollowUpService;
import org.start_up.tools.*;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {

        //pulls API key from environment variable OPENAI_API_KEY
        OpenAIClient client= OpenAIOkHttpClient.fromEnv();

        ToolRegistry registry= new ToolRegistry();
        CustomerRepository customerRepository= new CustomerRepository(
                System.getenv("DB_URL").trim(),
                System.getenv("DB_USER").trim(),
                System.getenv("DB_PASSWORD")
        );
        FollowUpRepository followUpRepository= new FollowUpRepository(
                System.getenv("DB_URL").trim(),
                System.getenv("DB_USER").trim(),
                System.getenv("DB_PASSWORD")
        );
        CustomerService customerService= new CustomerService(customerRepository);
        AuditService auditService= new AuditService(customerService);
        FollowUpService followUpService= new FollowUpService(followUpRepository, auditService);

        registry.register(new CalculatorTool());
        registry.register(new CurrentDateTool());
        registry.register(new CustomerLookupTool(customerService));
        registry.register(new CustomerAuditTool(auditService));
        registry.register(new CustomerSearchTool(customerService));
        registry.register(new CustomerBatchAuditTool(auditService));
        registry.register(new AuditCustomersByCriterionTool(auditService));
        registry.register(new CustomerStatusSummaryTool(customerService));
        registry.register(new CustomersRequiringAttentionTool(auditService));
        registry.register(new CreateCustomerFollowUpTool(followUpService));

        //accepts input from user
        Scanner scanner= new Scanner(System.in);
        ApprovalHandler approvalHandler= new ConsoleApprovalHandler(scanner);

        Agent agent= new Agent(client,registry,approvalHandler);

        System.out.println("AI Agent Started.");
        System.out.println("Type 'exit' to quit");

        while (true){
            System.out.print("You: ");
            String prompt= scanner.nextLine();

            if (prompt.equalsIgnoreCase("exit")){
                System.out.println("Goodbye.");
                break;
            }

            String answer= agent.ask(prompt);
            System.out.println("AI: " + answer);
        }

        scanner.close();
    }
}