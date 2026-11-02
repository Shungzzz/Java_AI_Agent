package org.start_up.tools;
import com.openai.models.responses.ResponseCreateParams;
import com.openai.models.responses.ResponseFunctionToolCall;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
public class ToolRegistry {

    private final Map<String, Tool> tools= new HashMap<>();
    public void  register(Tool tool){

        if (tool.getArgumentsClass() == null){
            throw new IllegalArgumentException(
                    "Cannot register tool '"
                                + tool.getName()
                                +"': arguments class is null"
            );
        }

        tools.put(tool.getName(), tool);
    }

    public void addToolsTo(ResponseCreateParams.Builder builder){
        for (Tool tool: tools.values()){

            Class<?> argsClass= tool.getArgumentsClass();

            if (argsClass == null){
                throw new IllegalStateException(
                        "Tool '" + tool.getName()
                                + "' returned null from"
                                + "getArgumentsClass()"
                );
            }
            builder.addTool(tool.getArgumentsClass());
        }
    }

    public Object execute(ResponseFunctionToolCall functionCall){

        Tool tool= tools.get(functionCall.name());

        if (tool == null){
            throw new IllegalArgumentException(
                    "Unknown Tool: "
                            + functionCall.name()
                            + ". Available tools: "
                            + tools.keySet()
            );
        }

        return tool.execute(functionCall);
    }

    public Tool getTool(String toolName){
        Tool tool= tools.get(toolName);

        if (tool == null){
            throw new IllegalArgumentException(
                    "Unknown Tool: "
                            + toolName
                            + ". Available tool: "
                            + tools.keySet()
            );
        }

        return tool;
    }

    public boolean requiresApproval(String toolName){
        Tool tool= tools.get(toolName);

        if (tool == null){
            throw new IllegalArgumentException(
                    "Unknown Tool: "
                        + toolName
                        + ". Available tool: "
                        + tools.keySet()
            );
        }

        return tool.requiresApproval();
    }

    public Collection<Tool> getTools(){
        return tools.values();

    }

}
