package org.start_up;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import org.start_up.approval.ApprovalHandler;
import org.start_up.approval.ConsoleApprovalHandler;
import org.start_up.approval.ConsoleManualFollowUpInputProvider;
import org.start_up.approval.ManualFollowUpInputProvider;
import org.start_up.client.CustomerApiClient;
import org.start_up.client.FollowUpApiClient;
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

        CustomerApiClient customerApiClient= new CustomerApiClient(serviceUrl);
        FollowUpApiClient followUpApiClient= new FollowUpApiClient(followServiceUrl);

        //Services
        CustomerService customerService= new CustomerService(customerApiClient);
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
        registry.register(new FollowUpLookupTool(followUpService));
        registry.register(new UpdateFollowUpStatusTool(followUpService));
        registry.register(new RetryFollowUpCreationTool(followUpService));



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

                System.err.println("[Agent Error] " + e.getClass().getSimpleName());

                if (Thread.currentThread().isInterrupted()){
                    break;
                }

                System.out.println(
                        "AI: An unexpected error prevented me "
                        + "from completing your request."
                );
            }

        }

        scanner.close();
    }
}