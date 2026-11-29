package org.start_up.model;

public record ToolFailure(

        boolean success,
        String toolName,
        ToolErrorCode errorCode,
        String message,
        Integer httpStatus,
        boolean writeOutcomeUnknown
) {
}
