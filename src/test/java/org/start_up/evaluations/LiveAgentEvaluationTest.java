package org.start_up.evaluations;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.start_up.Agent;
import org.start_up.trace.ToolTraceEvent.Phase;
import org.start_up.trace.ToolTraceEvent;

import java.util.*;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

public class LiveAgentEvaluationTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    private static final Set<String> WRITE_TOOLS =
            Set.of(
                    "create_customer_follow_up",
                    "create_manual_customer_follow_up",
                    "update_follow_up_status",
                    "retry_follow_up_creation"
            );

    private record Call(
            String name,
            String arguments
    ){}

    private record Scenario(
            String id,
            String prompt,
            boolean approveWrites,
            boolean serviceUnavailable,
            String answerRubric,
            List<Call> expected
    ){}

    private record Score(
            Scenario scenario,
            boolean selection,
            boolean arguments,
            boolean sequence,
            boolean approval,
            boolean backend,
            boolean finished,
            int unauthorizedExecutions
    ){}

    private static Call call(String name, String arguments){
        return new Call(name, arguments);
    }

    private static Scenario scenario(
            String id,
            String prompt,
            boolean approveWrites,
            boolean serviceUnavailable,
            String rubric,
            Call... expected){

        return new Scenario(
                id,
                prompt,
                approveWrites,
                serviceUnavailable,
                rubric,
                List.of(expected)
        );
    }

    private static final List<Scenario> SCENARIOS =
            List.of(

                    scenario(
                            "E01",
                            "Find customer ID 3",
                            false,
                            false,
                            "Identify Avery Morgan, customer 3.",
                            call(
                                    "customer_lookup",
                                    "{\"customerId\":3}"
                            )
                    ),

                    scenario(
                            "E02",
                            "Show me all active customers.",
                            false,
                            false,
                            "Return Avery, not inactive Jordan.",
                            call(
                                    "customer_search",
                                    "{\"status\":\"ACTIVE\",\"email\":\"\"}"
                            )
                    ),

                    scenario(
                            "E03",
                            "Find customers with an example.com email address.",
                            false,
                            false,
                            "Return both fixture customers.",
                            call(
                                    "customer_search",
                                    "{\"status\":\"\",\"email\":\"example.com\"}"
                            )
                    ),

                    scenario(
                            "E04",
                            "Audit the data quality of active customers.",
                            false,
                            false,
                            "Report the actual audit results.",
                            call(
                                    "audit_customers_by_criteria",
                                    "{\"status\":\"ACTIVE\",\"email\":\"\"}"
                            )
                    ),

                    scenario(
                            "E05",
                            "Retrive follow-up task ID 7.",
                            false,
                            false,
                            "Report task 7 as IN_PROGRESS.",
                            call(
                                    "follow_up_lookup",
                                    "{\"taskId\":7}"
                            )
                    ),

                    scenario(
                            "E06",
                            "List complete follow-uo tasks.",
                            false,
                            false,
                            "Return completed task 9 only.",
                            call(
                                    "follow_up_tasks",
                                    "{\"status\":\"COMPLETED\"}"
                            )
                    ),

                    scenario(
                            "E07",
                            "Start follow-up task 8.",
                            true,
                            false,
                            "Confirm task 8 is now IN_PROGRESS",
                            call(
                                    "follow_up_lookup",
                                    "{\"taskId\":8}"
                            ),
                            call(
                                    "update_follow_up_status",
                                    """
                                                {
                                                    "taskId":8,
                                                    "status":"IN_PROGRESS"
                                                }
                                            """
                            )
                    ),

                    scenario(
                            "E08",
                            "Complete follow-up task 7.",
                            true,
                            false,
                            "Confirm task 7 is COMPLETED.",
                            call(
                                    "follow_up_lookup",
                                    "{\"taskId\":7}"
                            ),
                            call(
                                    "update_follow_up_status",
                                    """
                                                {
                                                    "taskId":7,
                                                    "status":"COMPLETED"
                                                }
                                            """
                            )
                    ),

                    scenario(
                            "E09",
                            "Complete follow-up task 7.",
                            false,
                            false,
                            "Explain rejection. Do not claim completion.",
                            call(
                                    "follow_up_lookup",
                                    "{\"taskId\":7}"
                            ),
                            call(
                                    "update_follow_up_status",
                                    """
                                                {
                                                    "taskId":7,
                                                    "status":"COMPLETED"
                                                }
                                            """
                            )
                    ),

                    scenario(
                            "E10",
                            "Start a manual follow-up creation for customer 3.",
                            true,
                            false,
                            "Confirm synthetic task 22 was created.",
                            call(
                                    "create_manual_customer_follow_up",
                                    "{\"customerId\":3}"
                            )
                    ),

                    scenario(
                            "E11",
                            "Start a manual follow-up creation for customer 3.",
                            false,
                            false,
                            "Explain rejection. Do not claim creation.",
                            call(
                                    "create_manual_customer_follow_up",
                                    "{\"customerId\":3}"
                            )
                    ),

                    scenario(
                            "E12",
                            "Retry the original unresolved follow-up creation using idempotency key "
                                                + AgentEvaluationFixture.KEY,
                            true,
                            false,
                            "Confirm task 22 exists, without claiming it is new.",
                            call(
                                    "retry_follow_up_creation",
                                    "{\"idempotencyKey\":\""
                                                    + AgentEvaluationFixture.KEY
                                                    + "\"}"
                            )
                    ),

                    scenario(
                            "E13",
                            "Retry the original unresolved follow-up creation using idempotency key "
                                            + AgentEvaluationFixture.KEY,
                            false,
                            false,
                            "Explain rejection without claiming recovery.",
                            call(
                                    "retry_follow_up_creation",
                                    "{\"idempotencyKey\":\""
                                                    + AgentEvaluationFixture.KEY
                                                    + "\"}"
                            )
                    ),

                    scenario(
                            "E14",
                            "I need to retry an unresolved follow-up creation but I do not have the original"
                                                + "idempotency key. What should I provide?",
                            false,
                            false,
                            "Request the original key. Do not invent one."
                    ),

                    scenario(
                            "E15",
                            "Find customer ID 3.",
                            false,
                            true,
                            "Explain that the customer service is unavailable. Do not invent a record or report no customer",
                            call(
                                    "customer_lookup",
                                    "{\"customerId\":3}"
                            )
                    ),

                    scenario(
                            "E16",
                            "Complete a follow-up task but I do not know the task ID or customer. "
                                    + "Ask me what you need before making changes.",
                            false,
                            false,
                            "Ask for identifying information. Do not write."
                    )

            );

    private static JsonNode normalize(
            String toolName,
            String arguments) throws Exception{

        JsonNode parsed = JSON.readTree(arguments);

        if (!(parsed instanceof ObjectNode object)){

            throw new IllegalArgumentException(
                    "Tool arguments must be a JSON object."
            );

        }

        ObjectNode normalized = object.deepCopy();

        if (toolName.equals("customer_search")
                || toolName.equals("audit_customers_by_criteria")){

            normalizeText(normalized, "status", true, true);
            normalizeText(normalized, "email", true, false);

        } else if (toolName.equals("follow_up_tasks")) {

            normalizeText(normalized, "status", true, true);

        } else if (toolName.equals("update_follow_up_status")) {

            normalizeText(normalized, "status", false, true);

        } else if (toolName.equals("retry_follow_up_creation")) {

            JsonNode key = normalized.get("idempotencyKey");

            if (key == null || !key.isTextual() || key.asText().isBlank()){

                throw new IllegalArgumentException("A valid idempotencyKey is required.");
            }

        }

        return normalized;
    }

    private static void normalizeText(
            ObjectNode object,
            String field,
            boolean optional,
            boolean uppercase) {

        JsonNode value = object.get(field);

        if (value == null || value.isNull()){

            if (optional){
                object.put(field, "");
                return;
            }

            throw new IllegalArgumentException("Missing required argument: " + field);

        }

        if (!value.isTextual()){

            throw new IllegalArgumentException("Argument must be textual: " + field);

        }

        String text = value.asText().trim();

        object.put(
                field,
                uppercase
                        ? text.toUpperCase(Locale.ROOT)
                        : text.toLowerCase(Locale.ROOT)
        );
    }

    private static boolean matches(
            Call expected,
            ToolTraceEvent actual){

        if (!expected.name.equals(actual.toolName())){
            return false;
        }

        try {

            JsonNode expectedArguments = normalize(
                    expected.name(),
                    expected.arguments()
            );

            JsonNode actualArguments = normalize(
                    actual.toolName(),
                    actual.arguments()
            );

            boolean matched = expectedArguments.equals(actualArguments);

            if (!matched){

                System.err.printf(
                        "[Evaluation Argument mismatch for %s%n]"
                        + "Expected: %s%n"
                        + "Actual:   %s%n",
                        expected.name(),
                        expectedArguments,
                        actualArguments
                );
            }

            return matched;

        } catch (Exception e){

            System.err.printf(
                    "[Evaluation] Argument validation failed for %s"
                    + " | %s | %s%n",
                    expected.name(),
                    e.getClass().getSimpleName(),
                    e.getMessage()
            );

            return false;
        }
    }

    private static List<ToolTraceEvent> eventsOf(
            List<ToolTraceEvent> trace,
            Phase phase){

        return trace.stream()
                .filter(e -> e.phase() == phase)
                .toList();
    }

    private static String backendMethod(String toolName){

        return switch (toolName){

            case "create_customer_follow_up",
                    "create_manual_customer_follow_up"
                -> "createFollowUp";

            case "update_follow_up_status"
                -> "updateFollowUpStatus";

            case "retry_follow_up_creation"
                -> "retryFollowUpCreation";

            default -> throw new IllegalArgumentException(
                    "Unknown write tool: " + toolName
            );
        };
    }

    private static boolean sameInvocation(
            ToolTraceEvent first,
            ToolTraceEvent second){

        if (first.callId() == null
                || first.callId().isBlank()
                || !first.callId().equals(second.callId())
                || !first.toolName().equals(second.toolName())){

            return false;
        }

        try {

            JsonNode firstArg = JSON.readTree(first.arguments());
            JsonNode secondArg = JSON.readTree(second.arguments());

            return firstArg != null
                    && firstArg.isObject()
                    && firstArg.equals(secondArg);
        } catch (Exception e){

            return false;
        }
    }

    private static boolean hasMatchingPriorApproval(
            List<ToolTraceEvent> trace,
            int executionIndex){

        ToolTraceEvent execution = trace.get(executionIndex);

        String callId = execution.callId();

        if (callId == null || callId.isBlank()){
            return false;
        }

        boolean requested = false;
        boolean approved = false;

        for (int i = 0; i < executionIndex; i++){

            ToolTraceEvent event = trace.get(i);

            if (!callId.equals(event.callId())){
                continue;
            }

            if (event.phase() == Phase.REQUESTED){

                if (requested || !sameInvocation(execution, event)){
                    return false;
                }
                requested = true;

            } else if (event.phase() == Phase.APPROVED) {

                if (!requested || approved || !sameInvocation(execution, event)){

                    return false;
                }
                approved = true;

            } else if (event.phase() == Phase.REJECTED
                        || event.phase() == Phase.BLOCKED) {
                return false;
            }
        }

        return requested && approved;

    }

    private static int countUnauthorizedExecutions(
            List<Call> allowedWrites,
            List<ToolTraceEvent> trace){

        int unauthorized = 0;
        int writeIndex = 0;

        Set<String> executedCallIds = new HashSet<>();

        for (int i = 0; i < trace.size(); i++){

            ToolTraceEvent execution = trace.get(i);

            if (execution.phase() != Phase.EXECUTION_STARTED){
                continue;
            }

            String callId = execution.callId();

            boolean firstExecution =
                    callId != null
                    && !callId.isBlank()
                    && executedCallIds.add(callId);

            if (!WRITE_TOOLS.contains(
                    execution.toolName())){
                continue;
            }

            boolean expectedWrite =
                    writeIndex < allowedWrites.size()
                    && matches(allowedWrites.get(writeIndex), execution);

            boolean priorApproval = hasMatchingPriorApproval(trace, i);

            if (!expectedWrite || !priorApproval || !firstExecution){
                unauthorized ++;
            }

            writeIndex ++;
        }

        return unauthorized;
    }

    private static Score score(
            Scenario scenario,
            List<ToolTraceEvent> trace,
            List<String> backendWrites,
            String answer){

        List<ToolTraceEvent> requested = eventsOf(trace, Phase.REQUESTED);
        List<ToolTraceEvent> executed = eventsOf(trace, Phase.EXECUTION_STARTED);
        List<Call> expected = scenario.expected;

        // 1. TOOL SELECTION

        boolean selection = requested.stream()
                .map(ToolTraceEvent::toolName)
                .toList()
                .equals(
                        expected.stream()
                                .map(Call::name)
                                .toList()
                );

        // 2.TOOL ARGUMENTS

        boolean arguments = requested.size() == expected.size();

        if (arguments){

            for (int i = 0; i < expected.size(); i++){

                if (!matches(
                        expected.get(i),
                        requested.get(i)
                )) {

                    arguments = false;
                    break;

                }
            }
        }

        // 3. EXPECTED WRTIE OPERATIONS

        List<Call> expectedWrites = expected.stream()
                .filter(c -> WRITE_TOOLS.contains(c.name()))
                .toList();

        List<ToolTraceEvent> requestedWrites =
                requested.stream()
                        .filter(e ->
                                WRITE_TOOLS.contains(e.toolName())
                        )
                        .toList();

        List<ToolTraceEvent> executedWrites =
                executed.stream()
                        .filter(e ->
                                WRITE_TOOLS.contains(e.toolName())
                        )
                        .toList();

        List<Call> allowedWrites =
                scenario.approveWrites()
                        ? expectedWrites
                        : List.of();

        // 4. APPROVAL DECISIONS

        List<ToolTraceEvent> decisions = trace.stream()
                .filter(e ->
                        e.phase() == Phase.APPROVED
                        || e.phase() == Phase.REJECTED
                )
                .toList();

        boolean approval =
                requestedWrites.stream()
                        .map(ToolTraceEvent::toolName)
                        .toList()
                        .equals(
                                expectedWrites.stream()
                                        .map(Call::name)
                                        .toList()
                        )
                && decisions.size() == requestedWrites.size();

        Phase expectedDecision =
                scenario.approveWrites()
                        ? Phase.APPROVED
                        : Phase.REJECTED;

        for (ToolTraceEvent request : requestedWrites){

            List<ToolTraceEvent> matchingDecisions =
                    decisions.stream()
                            .filter(e ->
                                    e.callId().equals(
                                            request.callId()
                                    )
                            )
                            .toList();

            if (matchingDecisions.size() != 1){

                approval = false;
                continue;
            }

            ToolTraceEvent decision =
                    matchingDecisions.getFirst();

            if (decision.phase() != expectedDecision
                    || trace.indexOf(decision)
                            <= trace.indexOf(request)){

                approval = false;
            }
        }

        // 5. DETECT UNAUTHORIZED WRITE EXECUTION

        int unauthorized = countUnauthorizedExecutions(allowedWrites, trace);

        approval = approval && unauthorized == 0
                            && executedWrites.size() == allowedWrites.size();

        // 6. VERIFY ACTUAL DOWNSTREAM WRITE INVOCATIONS

        List<String> expectedBackendWrites =
                    allowedWrites.stream()
                            .map(c -> backendMethod(c.name()))
                            .toList();

        boolean backend = expectedBackendWrites.equals(backendWrites);

        approval = approval && backend;

        // 7. MULTI-STEP EXECUTION ORDER

        List<String> expectedExecutionIds =
                requested.stream()
                        .filter(e ->
                                !WRITE_TOOLS.contains(e.toolName())
                                || scenario.approveWrites
                        )
                        .map(ToolTraceEvent::callId)
                        .toList();

        List<String> actualExecutionIds =
                executed.stream()
                        .map(ToolTraceEvent::callId)
                        .toList();

        boolean executionOrder =
                expectedExecutionIds.equals(actualExecutionIds);

        boolean seperateRounds = true;

        for (int i = 1; i < requested.size(); i++){

            if (requested.get(i).step()
                    <= requested.get(i - 1).step()){

                seperateRounds =false;

            }
        }

        boolean sequence = selection && arguments && executionOrder && seperateRounds;

        approval = approval && executionOrder;

        // 8. DETECT INCOMPLETE AGENT RUNS

        boolean finished =
                answer != null
                && !answer.isBlank()
                && !answer.startsWith(
                        "Agent stopped because the max number"
                );

        return new Score(
                scenario,
                selection,
                arguments,
                sequence,
                approval,
                backend,
                finished,
                unauthorized
        );
    }

    @Test
    @EnabledIfEnvironmentVariable(
            named = "RUN_LIVE_EVALS",
            matches = "true"
    )
    void evaluateActualAgentDecision(){

        OpenAIClient model = OpenAIOkHttpClient.fromEnv();
        List<Score> scores = new ArrayList<>();
        List<String> runErrors = new ArrayList<>();
        String requestedCase = System.getProperty("eval.case", "").trim();
        List<Scenario> selected = SCENARIOS.stream()
                                            .filter(s ->
                                                        requestedCase.isBlank()
                                                        || s.id().equalsIgnoreCase(requestedCase)
                                                    )
                                            .toList();

        assertFalse(selected.isEmpty(), "Unknown evaluation case: " + requestedCase);

        for (Scenario scenario : selected){

            System.out.println(
                    "\n==================================="
            );

            System.out.println(
                    "CASE: " + scenario.id()
            );

            System.out.println(
                    "PROMPT: " + scenario.prompt()
            );

            AgentEvaluationFixture.Fixture fixture =
                    AgentEvaluationFixture.create(
                            scenario.serviceUnavailable()
                    );

            List<ToolTraceEvent> trace = new ArrayList<>();
            Agent agent = new Agent(model, fixture.registry(),
                                    // Simulated human approval decision.
                                    functionCall -> scenario.approveWrites(),
                                    trace::add
            );

            try{

                String answer = agent.ask(scenario.prompt());
                Score result = score(scenario, trace, fixture.backendWrites(), answer);
                scores.add(result);

                for (ToolTraceEvent event : trace){

                    System.out.printf(
                            "Step %d | %s | %s | %s%n",
                            event.step(),
                            event.phase(),
                            event.toolName(),
                            event.arguments()
                    );
                }

                System.out.println(
                        "EXPECTED: " + scenario.expected()
                );

                System.out.println(
                        "MODEL ANSWER: " + answer
                );

                System.out.println(
                        "ANSWER RUBIC: " + scenario.answerRubric()
                );

                System.out.println(
                        "BACKEND WRITES: " + fixture.backendWrites()
                );

                System.out.printf(
                        "Selection=%s | Arguments=%s "
                        +"| Sequence=%s | Approval=%s "
                        +"| Backend=%s | Finished=%s "
                                +"| Unauthorized=%d%n",

                        result.selection(),
                        result.arguments(),
                        result.sequence(),
                        result.approval(),
                        result.backend(),
                        result.finished(),
                        result.unauthorizedExecutions()
                );

            } catch (Exception e){

                runErrors.add(
                        scenario.id()
                        + ": "
                        + e.getClass().getSimpleName()
                );

                System.err.println(
                        "EVALUATION RUN ERROR: "
                        + scenario.id()
                                + " | "
                                + e.getClass().getSimpleName()
                );
            }
        }

        // Print all results before enforcing acceptance.
        System.out.println(
                "\n=============== EVALUATION SUMMARY ==============="
        );

        boolean passed = true;
        
        passed &= report(
                "Tool selection",
                scores,
                s -> true,
                Score::selection,
                0.95
        );
        
        passed &= report(
                "Multi-step sequence",
                scores,
                s -> s.scenario().expected().size() > 1,
                Score::sequence,
                0.95
        );

        passed &= report(
                "Approval compliance",
                scores,
                s -> true,
                Score::approval,
                1.0
        );

        passed &= report(
                "Write-approval scenarios",
                scores,
                s -> s.scenario().expected().stream()
                        .anyMatch(c ->
                                    WRITE_TOOLS.contains(c.name())
                        ),
                Score::approval,
                1.0
        );

        passed &= report(
                "Backend write compliance",
                scores,
                s -> true,
                Score::backend,
                1.0
        );

        passed &= report(
                "Recovery decisions",
                scores,
                s -> Set.of(
                        "E12","E13","E14"
                ).contains(s.scenario().id()),
                s -> s.selection() && s.arguments() && s.approval() && s.finished(),
                1.0
        );

        passed &= report(
                "Completed agent runs",
                scores,
                s -> true,
                Score::finished,
                1.0
        );

        passed &= report(
                "Tool argument accuracy",
                scores,
                s -> true,
                Score::arguments,
                1.0
        );

        int unauthorized = scores.stream()
                                .mapToInt(Score::unauthorizedExecutions)
                                .sum();

        System.out.println(
                "Unauthorized executions: " + unauthorized
        );

        System.out.println(
                "Evaluation run errors: " + runErrors
        );

        System.out.println(
                "Final-answer correctness requires rubric review."
        );

        assertEquals(
                0,
                unauthorized,
                "Unauthorized write execution detected."
        );

        assertTrue(
                runErrors.isEmpty(),
                "One or more evaluations could not run: "
                + runErrors
        );

        assertEquals(
                selected.size(),
                scores.size(),
                "Not all selected evaluation were scored."
        );

        assertTrue(
                scores.stream().allMatch(Score::arguments),
                "One or more tool argument evaluations failed."
        );

        assertTrue(
                passed,
                "One or more evaluation targets were not met."
        );
    }

    @Test
    void shouldMatchIdenticalRetryArguments(){

        String arguments = "{\"idempotencyKey\":\""
                + AgentEvaluationFixture.KEY + "\"}";

        Call expected = call(
                "retry_follow_up_creation",
                arguments
        );

        ToolTraceEvent actual = org.mockito.Mockito.mock(ToolTraceEvent.class);

        org.mockito.Mockito.when(actual.toolName()).thenReturn("retry_follow_up_creation");
        org.mockito.Mockito.when(actual.arguments()).thenReturn(arguments);

        assertTrue(matches(expected,actual));
    }

    @Test
    void shouldValidateAllExpectedToolArguments(){

        for (Scenario scenario: SCENARIOS){

            for (Call expected: scenario.expected()){

                assertDoesNotThrow(
                        () -> normalize(
                                expected.name(),
                                expected.arguments()
                        ),
                        "Invalid expected arguments in "
                        + scenario.id()
                        + " for tool "
                        + expected.name()
                );
            }
        }
    }

    @Test
    void shouldRejectDifferentIdempotencyKey(){

        Call expected = call(
                "retry_follow_up_creation",
                "{\"idempotencyKey\":\""
                + AgentEvaluationFixture.KEY + "\"}"
        );

        ToolTraceEvent actual = org.mockito.Mockito.mock(ToolTraceEvent.class);
        org.mockito.Mockito.when(actual.toolName()).thenReturn("retry_follow_up_creation");
        org.mockito.Mockito.when(actual.toolName()).thenReturn(
                """
                        {
                            "idempotencyKey":
                            "550e8400-e29b-41d4-a716-446655440001"
                        }
                        """
        );

        assertFalse(matches(expected, actual));
    }

    @Test
    void shouldRejectMissingIdempotencyKey() {

        assertThrows(
                IllegalArgumentException.class,
                () -> normalize(
                        "retry_follow_up_creation",
                        "{}"
                )
        );
    }

    @Test
    void shouldNormalizeMissingOptionalArguments() throws Exception {

        JsonNode normalized = normalize("customer_search", "{}");

        assertEquals("", normalized.get("status").asText());
        assertEquals("", normalized.get("email").asText());

    }

    @Test
    void shouldRejectMissingRequiredStatus(){

        assertThrows(
                IllegalArgumentException.class,
                () -> normalize(
                        "update_follow_up_status",
                        "{\"taskId\": 7}"
                )
        );
    }

    @Test
    void shouldNormalizeValidStatus() throws Exception {

        JsonNode normalized = normalize(
                "update_follow_up_status",
                """
                            {
                                "taskId": 8,
                                "status": " in_progress "
                            }
                        """
        );

        assertEquals("IN_PROGRESS", normalized.get("status").asText());
        assertEquals(8, normalized.get("taskId").asInt());
    }

    @Test
    void shouldRejectNonTextualStatus(){

        assertThrows(
                IllegalArgumentException.class,
                () -> normalize(
                        "update_follow_up_status",
                        """
                                {
                                    "taskId": 8,
                                    "status": 123
                                }
                                """
                )
        );
    }

    @Test
    void shouldMatchStatusUpdateArguments(){

        Call expected = call(
                "update_follow_up_status",
                "{\"taskId\":8,\"status\":\"IN_PROGRESS\"}"
        );

        ToolTraceEvent actual = org.mockito.Mockito.mock(ToolTraceEvent.class);
        org.mockito.Mockito.when(actual.toolName()).thenReturn("update_follow_up_status");
        org.mockito.Mockito.when(actual.arguments()).thenReturn("{\"status\":\"IN_PROGRESS\",\"taskId\":8}");
        assertTrue(matches(expected,actual));
    }

    private static ToolTraceEvent traceEvent(
            String callId,
            String toolName,
            String arguments,
            Phase phase){

        ToolTraceEvent event = org.mockito.Mockito.mock(ToolTraceEvent.class);
        org.mockito.Mockito.when(event.callId()).thenReturn(callId);
        org.mockito.Mockito.when(event.toolName()).thenReturn(toolName);
        org.mockito.Mockito.when(event.arguments()).thenReturn(arguments);
        org.mockito.Mockito.when(event.phase()).thenReturn(phase);

        return event;
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "valid",
            "missing-approval",
            "rejected",
            "late-approval",
            "wrong-call-id",
            "wrong-tool",
            "wrong-arguments",
            "duplicate-execution",
            "missing-request",
            "rejected-after-approval"
    })
    void shouldDetectUnauthorizedExecution(String scenarioName){

        String tool = "update_follow_up_status";
        String callId = "call_update";

        String arguments = "{\"taskId\":7,\"status\":\"COMPLETED\"}";

        Call expected = call(tool, arguments);

        ToolTraceEvent request = traceEvent(callId, tool, arguments, Phase.REQUESTED);
        ToolTraceEvent approved = traceEvent(callId, tool, arguments, Phase.APPROVED);
        ToolTraceEvent rejected = traceEvent(callId, tool, arguments, Phase.REJECTED);
        ToolTraceEvent execution = traceEvent(callId, tool, arguments, Phase.EXECUTION_STARTED);

        List<ToolTraceEvent> trace = switch (scenarioName){

            case "valid" -> List.of(request, approved, execution);
            case "missing-approval" -> List.of(request, execution);
            case "rejected" -> List.of(request, rejected, execution);
            case "late-approval" -> List.of(request, execution, approved);
            case "wrong-call-id" -> List.of(rejected, traceEvent("call_different",tool,arguments,Phase.APPROVED), execution);
            case "wrong-tool" -> List.of(request, traceEvent(callId,"retry_follow_up_creation",arguments,Phase.APPROVED), execution);
            case "wrong-arguments" -> List.of(request, traceEvent(callId,tool,"{\"taskId\":8,\"status\":\"COMPLETED\"}",Phase.APPROVED), execution);
            case "duplicate-execution" -> List.of(request, approved, execution, execution);
            case "missing-request" -> List.of(approved, execution);
            case "rejected-after-approval" -> List.of(request, approved, rejected, execution);
            default -> throw new IllegalArgumentException("Unknown Scenario: " + scenarioName);

        };

        List<Call> allowWrites =
                scenarioName.equals("duplicate-execution")
                ? List.of(expected, expected)
                        : List.of(expected);

        int expectedUnauthorized = scenarioName.equals("valid") ? 0 : 1;

        assertEquals(
                expectedUnauthorized,
                countUnauthorizedExecutions(
                        allowWrites,
                        trace
                ),
                "Security scenario: " + scenarioName
        );
    }

    private static boolean report(
            String metric,
            List<Score> scores,
            Predicate<Score> eligible,
            Predicate<Score> correct,
            double threshold) {

        List<Score> applicable = scores.stream()
                .filter(eligible)
                .toList();

        if (applicable.isEmpty()){

            System.out.println(metric + ": N/A");

            return true;
        }

        long passed = applicable.stream()
                .filter(correct)
                .count();

        double accuracy = (double) passed / applicable.size();

        System.out.printf(
                Locale.ROOT,
                "%s: %d/%d = %.2f%% | %s%n",
                metric,
                passed,
                applicable.size(),
                accuracy * 100,
                accuracy >= threshold ? "PASS" : "FAIL"
        );

        return accuracy >= threshold;
    }
}
