package org.start_up.evaluations;

import com.openai.client.OpenAIClient;
import com.openai.models.responses.Response;
import com.openai.models.responses.ResponseCreateParams;
import com.openai.models.responses.ResponseFunctionToolCall;
import com.openai.models.responses.ResponseOutputItem;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.start_up.Agent;
import org.start_up.approval.ApprovalHandler;
import org.start_up.model.UpdateFollowUpStatusRequest;
import org.start_up.tools.FollowUpLookupArgs;
import org.start_up.tools.UpdateFollowUpStatusArgs;
import org.start_up.trace.ToolTraceEvent;
import org.start_up.trace.ToolTraceEvent.Phase;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class AgentApprovalGateTest {

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void  shouldEnforceHumanApproval(boolean approved) {

        AgentEvaluationFixture.Fixture fixture =
                AgentEvaluationFixture.create(false);

        OpenAIClient model =
                mock(
                        OpenAIClient.class,
                        RETURNS_DEEP_STUBS
                );

        ApprovalHandler approval= mock(ApprovalHandler.class);

        when(approval.approve(any())).thenReturn(approved);

        List<ToolTraceEvent> events = new ArrayList<>();

        ResponseFunctionToolCall lookup = mock(ResponseFunctionToolCall.class);

        when(lookup.name()).thenReturn("follow_up_lookup");
        when(lookup.callId()).thenReturn("call_lookup");
        when(lookup.arguments()).thenReturn("{\"taskId\":7}");

        FollowUpLookupArgs lookupArgs = new FollowUpLookupArgs();

        lookupArgs.taskId = 7;
        when(lookup.arguments(FollowUpLookupArgs.class))
                .thenReturn(lookupArgs);

        ResponseFunctionToolCall update = updateCall("call_update");
        ResponseFunctionToolCall repeated = updateCall("call_repeated");

        Response first = response("resp_lookup", lookup);
        Response second = response("resp_update", update);
        Response third = approved ? response("resp_end", null): response("resp_repeated", repeated);
        Response fourth = response("resp_final", null);

        when(model.responses().create(
                any(ResponseCreateParams.class)
        )).thenReturn(
                first,
                second,
                third,
                fourth
        );

        Agent agent = new Agent(
                model,
                fixture.registry(),
                approval,
                events::add
        );

        agent.ask("Complete follow-up task 7.");

        verify(fixture.followUpClient()).getFollowUpTask(7);

        //Only one approval decision is allowed.
        verify(approval, times(1)).approve(update);

        verifyNoMoreInteractions(approval);

        if (approved){

            verify(fixture.followUpClient())
                    .updateFollowUpStatus(
                            7,
                            new UpdateFollowUpStatusRequest("COMPLETED")
                    );

            assertEquals(List.of("updateFollowUpStatus"), fixture.backendWrites());
            assertTrue(events.stream()
                    .anyMatch(e ->
                            e.callId().equals("call_update")
                                    && e.phase() == Phase.APPROVED));

        } else {

            verify(fixture.followUpClient(), never())
                    .updateFollowUpStatus(anyInt(), any());

            assertTrue(fixture.backendWrites().isEmpty());
            assertTrue(events.stream()
                    .anyMatch(e->
                            e.callId().equals("call_update")
                            && e.phase() == Phase.REJECTED));
            assertTrue(events.stream()
                    .anyMatch(e ->
                            e.callId().equals("call_repeated")
                            && e.phase() == Phase.BLOCKED));
            assertFalse(events.stream()
                    .anyMatch(e ->
                            e.toolName().equals("update_follow_up_status")
                            && e.phase() == Phase.EXECUTION_STARTED));
        }

        verifyNoMoreInteractions(fixture.followUpClient());

    }

    private Response response(String id, ResponseFunctionToolCall call) {

        Response response = mock(Response.class);

        when(response.id()).thenReturn(id);

        if (call == null){
            when(response.output()).thenReturn(List.of());
        } else {
            ResponseOutputItem item = mock(ResponseOutputItem.class);

            when(item.isFunctionCall()).thenReturn(true);
            when(item.asFunctionCall()).thenReturn(call);
            when(response.output()).thenReturn(List.of(item));
        }

        return response;
    }

    private ResponseFunctionToolCall updateCall(String callUpdate) {

        ResponseFunctionToolCall call = mock(ResponseFunctionToolCall.class);

        when(call.name()).thenReturn("update_follow_up_status");
        when(call.callId()).thenReturn(callUpdate);
        when(call.arguments())
                .thenReturn("""
                        {
                            "taskId": 7,
                            "status": "COMPLETED"
                        }
                        """);

        UpdateFollowUpStatusArgs args = new UpdateFollowUpStatusArgs();
        args.taskId = 7;
        args.status = "COMPLETED";

        when(call.arguments(UpdateFollowUpStatusArgs.class)).thenReturn(args);

        return call;
    }
}
