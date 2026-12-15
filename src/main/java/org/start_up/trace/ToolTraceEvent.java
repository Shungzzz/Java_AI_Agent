package org.start_up.trace;


import com.openai.models.responses.ResponseOutputMessage;

public record ToolTraceEvent(
        int step,
        String callId,
        String toolName,
        String arguments,
       Phase phase
) {
    public enum Phase{
        REQUESTED,
        APPROVED,
        REJECTED,
        BLOCKED,
        EXECUTION_STARTED
    }
}
