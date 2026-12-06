package org.start_up.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.start_up.model.ToolErrorCode;
import org.start_up.model.ToolFailure;

import java.io.IOException;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.net.http.HttpTimeoutException;

public class ToolExceptionHandler {

    public static ToolFailure handle(
            String toolName,
            RuntimeException exception,
            boolean writeAttempted
    ){

        ToolErrorCode errorCode;
        String message;
        Integer httpStatus = null;

        ApiHttpException httpException=
                findCause(exception, ApiHttpException.class);

        if (httpException != null){
            errorCode = ToolErrorCode.HTTP_ERROR;
            httpStatus = httpException.getStatusCode();
            message =httpException.getMessage();
        } else if (findCause(
                exception, HttpTimeoutException.class) != null) {
                errorCode = ToolErrorCode.REQUEST_TIMEOUT;
                message = "The microservice request timed out.";
        } else if (findCause(
                exception, ConnectException.class) != null
                || findCause(
                        exception, UnknownHostException.class) != null) {
                errorCode = ToolErrorCode.SERVICE_UNAVAILABLE;
                message = "Unable to connect to a required microservice.";
        } else if (findCause(
                exception, JsonProcessingException.class) != null) {
                errorCode = ToolErrorCode.INVALID_RESPONSE;
                message = "Unable to process the JSON request or response.";
        } else if (findCause(
                exception, IOException.class) != null) {
                errorCode = ToolErrorCode.SERVICE_UNAVAILABLE;
                message ="Communication with a required service failed.";
        } else if (exception instanceof IllegalArgumentException) {
                errorCode = ToolErrorCode.INVALID_REQUEST;
                message ="Invalid tool argument or API request configuration.";
        } else {
                errorCode = ToolErrorCode.INTERNAL_ERROR;
                message = "An unexpected tool execution error occurred.";
        }

        if (writeAttempted){
                message += " The write outcome is unconfirmed. "
                        + "Verify the existing data before retrying.";
        }

        PendingFollowUpException pending= findCause(exception, PendingFollowUpException.class);

        if (pending != null){

            if (pending.getCause() == null){

                errorCode= ToolErrorCode.WRITE_BLOCKED;

                message = "An earlier follow-up creation is still unresolved.";
            }

            message += " Idempotency-Key: " + pending.getIdempotencyKey();

            if (httpStatus != null
                && (httpStatus == 400 || httpStatus == 409)){

                message += ". Reconcile the original operation before attempting another write.";

            } else {

                message += ". Ask the user to explicitly approve retrying the original operation.";
            }

            message += ". Ask the user to explicitly approve retrying the original operation.";
        }

        System.err.println(
                "[Tool Error] "
                + toolName
                + " | "
                + errorCode
                + " | "
                +exception.getClass().getSimpleName()
        );

        return new ToolFailure(
                false,
                toolName,
                errorCode,
                message,
                httpStatus,
                writeAttempted
        );
    }

    private static <T extends Throwable> T findCause(
            Throwable exception,
            Class<T> exceptionType) {

        Throwable current= exception;

        while (current != null){

            if (exceptionType.isInstance(current)){
                return exceptionType.cast(current);
            }

            current= current.getCause();
        }

        return null;
    }
}
