import org.start_up.client.CustomerApiClient;
import org.start_up.client.FollowUpApiClient;
import org.start_up.model.FollowUpTask;
import org.start_up.model.UpdateFollowUpStatusRequest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

// Standalone lab entry point. It never constructs a model client or enters the agent loop.
public final class CheckStack {
    private static final String REASON = "Lesson 19 persistence check";
    private static final String BASE = System.getenv("FOLLOW_UP_SERVICE_URL");
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();

    public static void main(String[] args) throws Exception {
        var customers = new CustomerApiClient(System.getenv("CUSTOMER_SERVICE_URL"));
        var tasks = new FollowUpApiClient(BASE);
        var customer = customers.findById(3L).orElseThrow();
        check(Long.valueOf(3).equals(customer.customerId())
                && "test@example.com".equals(customer.email()), "Wrong customer fixture");
        int count = tasks.getFollowUpTasks().size();
        System.out.println("PASS customer 3 and follow-up list (rows returned: " + count + ")");

        if (args.length == 0) return;
        if (args.length == 1 && "write".equals(args[0])) {
            // Explicit opt-in. One synthetic task per invocation, in the Compose lab only.
            check("http://follow-up-service:8082".equals(BASE), "Unexpected lab write target");
            String key = UUID.randomUUID().toString();
            int id = post(key, REASON, 201);
            check(id > 0 && id == post(key, REASON, 200), "Replay returned another task");
            post(key, "Changed lesson request", 409);
            verify(tasks.getFollowUpTask(id), id, "PENDING");
            verify(tasks.updateFollowUpStatus(id,
                    new UpdateFollowUpStatusRequest("IN_PROGRESS")), id, "IN_PROGRESS");
            verify(tasks.updateFollowUpStatus(id,
                    new UpdateFollowUpStatusRequest("COMPLETED")), id, "COMPLETED");
            check(id == post(key, REASON, 200), "Replay after completion changed task ID");
            verify(tasks.getFollowUpTask(id), id, "COMPLETED");
            System.out.println("PASS create 201, replay 200, conflict 409, lifecycle and replay");
            System.out.println("TASK_ID=" + id);
        } else if (args.length == 2 && "verify".equals(args[0])) {
            int id = Integer.parseInt(args[1]);
            verify(tasks.getFollowUpTask(id), id, "COMPLETED");
            System.out.println("PASS persisted task " + id + " is COMPLETED");
        } else {
            throw new IllegalArgumentException("Use CheckStack, CheckStack write or CheckStack verify <id>");
        }
    }

    // The production client generates its own keys. Use raw HTTP here to replay a fixed
    // key and check the exact HTTP statuses and Location returned by FollowUpController.
    private static int post(String key, String reason, int expected) throws Exception {
        String body = """
                {"customerId":3,"reason":"%s","severity":"MEDIUM",
                 "recommendedAction":"CONTACT_CUSTOMER"}
                """.formatted(reason);
        var request = HttpRequest.newBuilder(URI.create(BASE + "/follow-ups"))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("Idempotency-Key", key)
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        var response = HTTP.send(request, HttpResponse.BodyHandlers.discarding());
        check(response.statusCode() == expected,
                "Expected HTTP " + expected + ", received " + response.statusCode());
        if (expected == 409) return -1;
        String path = URI.create(response.headers().firstValue("Location").orElseThrow()).getPath();
        check(path.matches("/follow-ups/[1-9][0-9]*"), "Unexpected Location header");
        return Integer.parseInt(path.substring(path.lastIndexOf('/') + 1));
    }

    private static void verify(FollowUpTask task, int id, String status) {
        check(Integer.valueOf(id).equals(task.taskId()) && Long.valueOf(3).equals(task.customerId())
                && REASON.equals(task.reason()) && status.equals(task.status()),
                "Unexpected state for task " + id + ", expected " + status);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }
}
