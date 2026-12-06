package org.start_up.tools;

import org.junit.jupiter.api.Test;
import org.start_up.services.FollowUpService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ToolApprovalTest {

    @Test
    void shouldRequireApprovalForRetryTool(){

        FollowUpService service =
                mock(FollowUpService.class);

        ToolRegistry registry = new ToolRegistry();

        registry.register(
                new RetryFollowUpCreationTool(service)
        );

        assertTrue(
                registry.requiresApproval(
                        "retry_follow_up_creation"
                )
        );

        verifyNoInteractions(service);
    }

    @Test
    void shouldRequireApprovalForStatusUpdate(){

        FollowUpService service = mock(FollowUpService.class);

        ToolRegistry registry = new ToolRegistry();

        registry.register(new UpdateFollowUpStatusTool(service));

        assertTrue(registry.requiresApproval("update_follow_up_status"));
    }

    @Test
    void shouldNotRequireApprovalForLookup(){

        FollowUpService service = mock(FollowUpService.class);

        ToolRegistry registry = new ToolRegistry();

        registry.register(new FollowUpLookupTool(service));

        assertFalse(registry.requiresApproval("follow_up_lookup"));
    }


}
