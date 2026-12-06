package org.start_up.exception;

import org.junit.jupiter.api.Test;
import org.start_up.model.ToolErrorCode;
import org.start_up.model.ToolFailure;

import java.net.ConnectException;
import java.net.http.HttpTimeoutException;

import static org.junit.jupiter.api.Assertions.*;

public class ToolExceptionHandlerTest {

    private static final String TOOL = "follow_up_tasks";

    private static final String KEY = "550e8400-e29b-41d4-a716-446655440000";

    @Test
    void shouldClassifyConnectionFailure(){

        RuntimeException exception =
                new IllegalStateException(
                        "Service unavailable",
                        new ConnectException()
                );

        ToolFailure result =
                ToolExceptionHandler.handle(
                        TOOL, exception, false
                );

        assertFalse(result.success());

        assertEquals(
                ToolErrorCode.SERVICE_UNAVAILABLE,
                result.errorCode()
        );

        assertFalse(result.writeOutcomeUnknown());
    }

    @Test
    void shouldClassifyRequestTimeout(){

        RuntimeException exception =
                new IllegalStateException(
                        "Request failed",
                        new HttpTimeoutException("Timeout")
                );

        ToolFailure result =
                ToolExceptionHandler.handle(
                        TOOL, exception, false
                );

        assertEquals(
                ToolErrorCode.REQUEST_TIMEOUT,
                result.errorCode()
        );
    }

    @Test
    void shouldPreserveHttpStatusCode(){

        ApiHttpException exception =
                new ApiHttpException("Follow-Up Service", 409);

        ToolFailure result =
                ToolExceptionHandler.handle(
                        TOOL, exception, false
                );

        assertEquals(
                ToolErrorCode.HTTP_ERROR,
                result.errorCode()
        );

        assertEquals(409, result.httpStatus());
    }

    @Test
    void shouldClassifyBlockedCreation(){

        PendingFollowUpException exception=
                new PendingFollowUpException(KEY, null);

        ToolFailure result =
                ToolExceptionHandler.handle(
                        "create_manual_customer_follow_up",
                        exception,
                        true
                );

        assertEquals(
                ToolErrorCode.WRITE_BLOCKED,
                result.errorCode()
        );

        assertTrue(result.message().contains(KEY));
    }

    @Test
    void shouldPreservePendingOperationKey(){

        PendingFollowUpException exception =
                new PendingFollowUpException(
                        KEY,
                        new IllegalStateException(
                                "Connection failed",
                                new ConnectException()
                        )
                );

        ToolFailure results =
                ToolExceptionHandler.handle(
                        "create_manual_customer_follow_up",
                        exception,
                        true
                );

        assertFalse(results.success());

        assertEquals(
                ToolErrorCode.SERVICE_UNAVAILABLE,
                results.errorCode()
        );

        assertTrue(results.writeOutcomeUnknown());
        assertTrue(results.message().contains(KEY));
    }

}
