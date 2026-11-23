package org.start_up;
import com.openai.client.OpenAIClient;
import com.openai.models.ChatModel;
import com.openai.models.responses.*;

import org.start_up.approval.ApprovalHandler;
import org.start_up.model.ToolApprovalResult;
import org.start_up.tools.ToolRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class Agent {

    private final OpenAIClient client;
    private final ToolRegistry toolRegistry;
    private final ApprovalHandler approvalHandler;
    private static final int MAX_AGENT_STEPS= 10;

    public Agent(OpenAIClient client, ToolRegistry toolRegistry, ApprovalHandler approvalHandler){
        this.client= client;
        this.toolRegistry = toolRegistry;
        this.approvalHandler = approvalHandler;
    }

    public String ask(String prompt){

        List<ResponseInputItem> inputs= new ArrayList<>();

        inputs.add(
                ResponseInputItem.ofMessage(
                        ResponseInputItem.Message
                        .builder().addInputTextContent(prompt)
                        .role(ResponseInputItem.Message.Role.USER)
                        .build()
                )
        );

        ResponseCreateParams.Builder builder= ResponseCreateParams.builder()
                .model(ChatModel.GPT_5_2)
                .instructions("""
                    You are a business operations AI agent.
                
                    TOOL SELECTION RULES:
                
                    - Use customer_lookup to retrieve a customer by ID.
                    - Use customer_search to find, filter, or list customers.
                    - Use audit_customers_by_criteria only when
                      the user requests an audit or data validation.
                    - Do not perform an audit when the user only
                      requests customer information.
                    - Never interpret a service failure as an empty result.
                """);

        toolRegistry.addToolsTo(builder);
        builder.input(ResponseCreateParams.Input.ofResponse(inputs));

        Response response= client.responses().create(builder.build());

        /*
        *   AGENT LOOP
        */

        for (int step=0; step< MAX_AGENT_STEPS; step++){

            List<ResponseInputItem> toolOutputs= new ArrayList<>();
            boolean toolCalled = false;

            for (var item: response.output()){
                if (item.isFunctionCall()){
                    toolCalled= true;
                    ResponseFunctionToolCall functionCall= item.asFunctionCall();

                    System.out.println("[Agent] Calling tool: " + functionCall.name());
                    /*
                    * Execute the tool requested by the model
                    */
                    Object result;

                    if (toolRegistry.requiresApproval(functionCall.name())){

                        boolean approved= approvalHandler.approve(functionCall);

                        if (approved){
                            System.out.println("[Agent] Action approved.");

                            result= toolRegistry.execute(functionCall);
                        }else{

                            System.out.println("[Agent] Action rejected.");
                            result= new ToolApprovalResult(
                                    false,
                                    functionCall.name(),
                                    "User rejected the action."
                            );
                        }
                    }else{

                        result= toolRegistry.execute(functionCall);
                    }

                    System.out.println("[Agent] Tool Results: " + result);

                    //Send result back to model
                    toolOutputs.add(
                            ResponseInputItem.ofFunctionCallOutput(
                                    ResponseInputItem
                                            .FunctionCallOutput
                                            .builder()
                                            .callId(functionCall.callId())
                                            .outputAsJson(result)
                                            .build()
                            )
                    );
                }
            }

            /*
            * No function calls means the model
            * has finished it's work
            */

            if (!toolCalled){
                return extractTextFromResponse(response);
            }

            /*
            * Continue from response that
            * request the tool
            */
            ResponseCreateParams.Builder nextRequest= ResponseCreateParams.builder()
                    .model(ChatModel.GPT_5_2)
                    .previousResponseId(response.id())
                    .instructions("""
                        You are a business operations AI agent.
                    
                        TOOL SELECTION RULES:
                    
                        - Use customer_lookup to retrieve a customer by ID.
                        - Use customer_search to find, filter, or list customers.
                        - Use audit_customers_by_criteria only when
                          the user requests an audit or data validation.
                        - Do not perform an audit when the user only
                          requests customer information.
                        - Never interpret a service failure as an empty result.
                    """);

            toolRegistry.addToolsTo(nextRequest);

            nextRequest.input(ResponseCreateParams.Input.ofResponse(toolOutputs));

            response= client.responses().create(nextRequest.build());
        }

        return "Agent stopped because the max number "
                + "of tool steps was reached.";
    }

    private String extractTextFromResponse(Response response){
        return response.output().stream()
                .flatMap(item -> item.message().stream())
                .flatMap(message -> message.content().stream())
                .flatMap(content -> content.outputText().stream())
                .map(ResponseOutputText::text)
                .collect(Collectors.joining());
    }
}
