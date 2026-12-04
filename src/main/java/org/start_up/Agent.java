package org.start_up;
import com.openai.client.OpenAIClient;
import com.openai.models.ChatModel;
import com.openai.models.responses.*;

import org.start_up.approval.ApprovalHandler;
import org.start_up.exception.ToolExceptionHandler;
import org.start_up.model.ToolApprovalResult;
import org.start_up.model.ToolErrorCode;
import org.start_up.model.ToolFailure;
import org.start_up.tools.ToolRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class Agent {

    private final OpenAIClient client;
    private final ToolRegistry toolRegistry;
    private final ApprovalHandler approvalHandler;
    private static final int MAX_AGENT_STEPS= 10;

    private static final String AGENT_INSTRUCTIONS = """
            You are a business operations AI agent.
                        
                    TOOL SELECTION RULES:
                        
                    - Use customer_lookup to retrieve a customer by ID.
                    - Use customer_search to find, filter, or list customers.
                    - Use audit_customers_by_criteria only when the user
                      requests an audit or data validation.
                    - Do not perform an audit when the user only requests
                      customer information.
                    - Use follow_up_lookup to retrieve a follow-up task by task ID.
                    - Use follow_up_tasks to list or filter follow-up tasks.
                    - Use update_follow_up_status to start, complete or cancel
                      an existing follow-up task.
                    - Never confuse a customer ID with a follow-up task ID.
                    - Retrieve the task before requesting a status update.
                    - If the intended follow-up task cannot be identified,
                      ask the user for clarification.
                    - Never create a new follow-up task when the user
                      requests an update to an existing task.
                    - Do not bypass human approval for status updates.
                    - If a status update returns HTTP 409, explain that
                      the requested update conflicts with the current state.
                    - Never claim a task was updated unless the tool
                      confirms the update.
                        
                    ERROR HANDLING RULES:
                        
                    - Never interpret a service failure as an empty result.
                    - When a tool returns success=false, examine its error code.
                    - Explain tool failures clearly to the user.
                    - Never fabricate customer records or follow-up tasks.
                    - Never claim an unsuccessful operation succeeded.
                    - Do not automatically retry a failed tool call.
                    - Do not repeat an action rejected by the user.
                    - If writeOutcomeUnknown is true, explain that the
                      operation may have succeeded and must be verified.
                    - Do not expose internal stack traces to the user.
                    - Never generate or invent an idempotency key.
                    - When a follow-up creation fails with an unresolved
                      idempotency key, explain the failure to the user
                      and provide the key.
                    - Use retry_follow_up_creation only when the user
                      explicitly requests retrying the original operation.
                    - Never use a new creation tool to retry an
                      unresolved follow-up creation.
                    - A retry must reuse the original idempotency key
                      and original request payload.
                    - Human approval is required before retrying.
                    - A successful retry confirms the task exists.
                      Do not claim that a new task was necessarily created.
                    - Never automatically retry an HTTP 409 conflict.
            """;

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
                .instructions(AGENT_INSTRUCTIONS);

        toolRegistry.addToolsTo(builder);
        builder.input(ResponseCreateParams.Input.ofResponse(inputs));

        Response response= client.responses().create(builder.build());

        boolean writesBlocked = false;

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
                    *
                    * Approval logic for write operations, Result declarations and execution block
                    *
                    *  ToolFailure object can be serialized and returned to OpenAI model using
                    * original function call ID
                    */

                    Object result;

                    boolean writeAttempted = false;
                    boolean requiresApproval= false;

                    try {
                        requiresApproval =
                                toolRegistry.requiresApproval(functionCall.name());

                        if (requiresApproval){
                            if (writesBlocked){

                                result = new ToolFailure(
                                        false,
                                        functionCall.name(),
                                        ToolErrorCode.WRITE_BLOCKED,
                                        "Further writes are blocked for this request.",
                                        null,
                                        false
                                );
                            } else {

                                boolean approved=
                                        approvalHandler.approve(functionCall);

                                if (approved){

                                    System.out.println("[Agent] Action approved.");
                                    writeAttempted = true;
                                    result = toolRegistry.execute(functionCall);
                                } else {

                                    System.out.println("[Agent] Action rejected.");
                                    writesBlocked = true;
                                    result= new ToolApprovalResult(
                                            false,
                                            functionCall.name(),
                                            "User rejected the action."
                                    );
                                }
                            }
                        } else {
                            result = toolRegistry.execute(functionCall);
                        }

                        if (result == null){
                            throw new IllegalStateException(
                                    "Tool returned a null result."
                            );
                        }
                    } catch (RuntimeException e){

                        if (Thread.currentThread().isInterrupted()){
                            throw e;
                        }
                        if (requiresApproval){
                            writesBlocked = true;
                        }

                        result = ToolExceptionHandler.handle(
                                functionCall.name(),
                                e,
                                writeAttempted
                        );
                    }

                    System.out.println("[Agent] Tool result type: "
                            + result.getClass().getSimpleName());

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
            * requested the tool
            */
            ResponseCreateParams.Builder nextRequest= ResponseCreateParams.builder()
                    .model(ChatModel.GPT_5_2)
                    .previousResponseId(response.id())
                    .instructions(AGENT_INSTRUCTIONS);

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
