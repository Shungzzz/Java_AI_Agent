package org.start_up;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import org.start_up.approval.ApprovalHandler;
import org.start_up.approval.ConsoleApprovalHandler;
import org.start_up.approval.ConsoleManualFollowUpInputProvider;
import org.start_up.approval.ManualFollowUpInputProvider;
import org.start_up.client.CustomerApiClient;
import org.start_up.client.FollowUpApiClient;
import org.start_up.repository.CustomerRepository;
import org.start_up.services.AuditService;
import org.start_up.services.CustomerService;
import org.start_up.services.FollowUpService;
import org.start_up.tools.*;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {

        //pulls API key from environment variable OPENAI_API_KEY
        OpenAIClient client= OpenAIOkHttpClient.fromEnv();
        String serviceUrl= System.getenv()
                .getOrDefault(
                        "CUSTOMER_SERVICE_URL",
                        "http://localhost:8081"
                );

        String followServiceUrl= System.getenv()
                .getOrDefault(
                        "FOLLOW_UP_SERVICE_URL",
                        "http://localhost:8082"
                );

        ToolRegistry registry= new ToolRegistry();

        CustomerRepository customerRepository= new CustomerRepository(
                System.getenv("DB_URL").trim(),
                System.getenv("DB_USER").trim(),
                System.getenv("DB_PASSWORD")
        );

        CustomerApiClient customerApiClient= new CustomerApiClient(serviceUrl);
        FollowUpApiClient followUpApiClient= new FollowUpApiClient(followServiceUrl);

        CustomerService customerService= new CustomerService(customerRepository);
        AuditService auditService= new AuditService(customerApiClient);
        FollowUpService followUpService= new FollowUpService(followUpApiClient, auditService, customerApiClient);

        //accepts input from user
        Scanner scanner= new Scanner(System.in);
        ApprovalHandler approvalHandler= new ConsoleApprovalHandler(scanner);
        ManualFollowUpInputProvider manualFollowUpInputProvider= new ConsoleManualFollowUpInputProvider(scanner);

        registry.register(new CalculatorTool());
        registry.register(new CurrentDateTool());
        registry.register(new CustomerLookupTool(customerApiClient));
        registry.register(new CustomerAuditTool(auditService));
        registry.register(new CustomerSearchTool(customerApiClient));
        registry.register(new CustomerBatchAuditTool(auditService));
        registry.register(new AuditCustomersByCriterionTool(auditService));
        registry.register(new CustomerStatusSummaryTool(customerService));
        registry.register(new CustomersRequiringAttentionTool(auditService));
        registry.register(new CreateCustomerFollowUpTool(followUpService));
        registry.register(new CreateManualCustomerFollowUpTool(followUpService, manualFollowUpInputProvider));
        registry.register(new FollowUpTaskTool(followUpService));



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

            try {

                String answer= agent.ask(prompt);
                System.out.println("AI: " + answer);

            } catch (Exception e){

                System.err.println("[Agent Error] " + e.getMessage());

                System.out.println(
                        "AI: I was unable to complete your request. "
                        + "Please verify that the required "
                        + "microservices are running."
                );
            }

        }

        scanner.close();
    }
}