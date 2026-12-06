package org.start_up.client;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.start_up.exception.ApiHttpException;
import org.start_up.exception.PendingFollowUpException;
import org.start_up.model.CreateFollowUpRequest;
import org.start_up.model.FollowUpTask;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;
public class FollowUpApiClientTest {

    private HttpServer server;
    private FollowUpApiClient client;

    private record Reply(
            int status,
            String body
    ){}

    private record ReceivedRequest(
            String method,
            String key,
            String body
    ){}

    private final Queue<Reply> replies = new ConcurrentLinkedQueue<>();
    private final List<ReceivedRequest> received = new CopyOnWriteArrayList<>();
    private static final CreateFollowUpRequest REQUEST =
            new CreateFollowUpRequest(
                    3L,
                    "Automated recovery test",
                    "MEDIUM",
                    "CONTACT_CUSTOMER"
            );

    private static final String SUCESS_BODY = """
            {
                "taskId": 22,
                "customerId": 3,
                "reason": "Automated recovery test",
                "severity": "MEDIUM",
                "recommendedAction": "CONTACT_CUSTOMER",
                "status": "PENDING",
                "createdAt": "2026-12-03T10:00:00",
                "updatedAt": "2026-12-03T10:00:00"
            }
            """;

    @BeforeEach
    void setUp() throws Exception{

        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );

        server.createContext(
                "/follow-ups",
                exchange -> {

                    try {
                        String body = new String(
                                exchange.getRequestBody().readAllBytes(),
                                StandardCharsets.UTF_8
                        );

                        String key =
                                exchange.getRequestHeaders()
                                        .getFirst("Idempotency-Key");

                        received.add(
                                new ReceivedRequest(
                                        exchange.getRequestMethod(),
                                        key,
                                        body
                                )
                        );

                        Reply reply = replies.poll();

                        if (reply == null){

                            reply = new Reply(
                                    500,
                                    "{\"error\":\"Unexpected request\"}"
                            );
                        }

                        byte[] bytes =
                                reply.body.getBytes(
                                        StandardCharsets.UTF_8
                                );

                        exchange.getResponseHeaders().set(
                                "Content-Type",
                                "application/json"
                        );

                        exchange.sendResponseHeaders(
                                reply.status,
                                bytes.length
                        );

                        exchange.getResponseBody().write(bytes);
                    } finally {

                        exchange.close();

                    }
                }
        );

        server.start();

        client = new FollowUpApiClient(
                "http://127.0.0.1:"
                + server.getAddress().getPort()
        );
    }

    @AfterEach
    void tearDown(){

        if (server != null){
            server.stop(0);
        }

    }

    @Test
    void shouldSendIdempotencyKeyOnCreation(){

        replies.add(new Reply(201, SUCESS_BODY));

        FollowUpTask task = client.createFollowUp(REQUEST);

        assertEquals(22, task.taskId());
        assertEquals(1, received.size());

        ReceivedRequest request = received.getFirst();

        assertEquals("POST", request.method());
        assertNotNull(request.key());

        assertDoesNotThrow(
                () -> UUID.fromString(request.key())
        );
    }

    @Test
    void shouldRetryWithOriginalKeyAndPayload(){

        replies.add(
                new Reply(500, "{\"error\":\"Failure\"}")
        );

        replies.add(new Reply(200, SUCESS_BODY));

        PendingFollowUpException exception =
                assertThrows(
                        PendingFollowUpException.class,
                        () -> client.createFollowUp(REQUEST)
                );

        String originalKey = exception.getIdempotencyKey();

        //Another creation must be blocked.
        assertThrows(
                PendingFollowUpException.class,
                () -> client.createFollowUp(REQUEST)
        );

        assertEquals(1, received.size());

        // A different retry key must be rejected.
        assertThrows(
                IllegalArgumentException.class,
                () -> client.retryFollowUpCreation(
                        UUID.randomUUID().toString()
                )
        );

        assertEquals(1, received.size());

        //Recover the original operation.
        FollowUpTask recovered =
                client.retryFollowUpCreation(originalKey);

        assertEquals(22, recovered.taskId());
        assertEquals(2, received.size());

        assertEquals(
                received.get(0).body,
                received.get(1).body()
        );

        assertEquals(
                originalKey,
                received.get(1).key()
        );

        //The successful retry should clear the pending
        //operation and allow a new creation.
        replies.add(new Reply(201, SUCESS_BODY));

        client.createFollowUp(REQUEST);

        assertEquals(3, received.size());

        assertNotEquals(
                originalKey,
                received.get(2).key()
        );
    }

    @Test
    void shouldRetainPendingOperationForInvalidJson(){

        replies.add(new Reply(201, "invalid JSON"));
        replies.add(new Reply(200, SUCESS_BODY));

        PendingFollowUpException exception =
                assertThrows(
                        PendingFollowUpException.class,
                        () -> client.createFollowUp(REQUEST)
                );

        FollowUpTask task =
                client.retryFollowUpCreation(
                        exception.getIdempotencyKey()
                );

        assertEquals(22, task.taskId());

        assertEquals(
                received.get(0).key(),
                received.get(1).key()
        );

        assertEquals(
                received.get(0).body(),
                received.get(1).body()
        );
    }

    @Test
    void shouldClearPendingAfterInitialBadRequest(){

        replies.add(
                new Reply(400, "{\"error\":\"Bad Request\"}")
        );

        ApiHttpException exception =
                assertThrows(
                        ApiHttpException.class,
                        () -> client.createFollowUp(REQUEST)
                );

        assertEquals(400, exception.getStatusCode());

        replies.add(new Reply(201, SUCESS_BODY));

        client.createFollowUp(REQUEST);

        assertEquals(2, received.size());

        assertNotEquals(
                received.get(0).key(),
                received.get(1).key()
        );
    }

    @Test
    void shouldRetainPendingOperationAfterRetryConflict(){

        replies.add(
                new Reply(500, "{\"error\":\"Failure\"}")
        );

        replies.add(
                new Reply(409, "{\"error\":\"Conflict\"}")
        );

        PendingFollowUpException originalFailure =
                assertThrows(
                        PendingFollowUpException.class,
                        () -> client.createFollowUp(REQUEST)
                );

        String key =
                originalFailure.getIdempotencyKey();

        PendingFollowUpException retryFailure =
                assertThrows(
                        PendingFollowUpException.class,
                        () -> client.retryFollowUpCreation(key)
                );

        assertEquals(
                key,
                retryFailure.getIdempotencyKey()
        );

        assertInstanceOf(
                ApiHttpException.class,
                retryFailure.getCause()
        );

        //An unresolved operation must still block creation
        //using a new idempotency key.
        assertThrows(
                PendingFollowUpException.class,
                () -> client.createFollowUp(REQUEST)
        );

        assertEquals(2, received.size());
    }
}
