package org.start_up.tools;
import com.openai.models.responses.ResponseFunctionToolCall;

public interface Tool {

    String getName();
    Class<?> getArgumentsClass();
    Object execute(ResponseFunctionToolCall functionCall);

    default boolean requiresApproval(){
        return false;
    }
}
