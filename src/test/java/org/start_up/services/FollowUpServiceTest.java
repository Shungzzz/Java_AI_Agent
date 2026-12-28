package org.start_up.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.start_up.client.CustomerApiClient;
import org.start_up.client.FollowUpApiClient;
import org.start_up.model.FollowUpTask;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FollowUpServiceTest {

    @Mock
    private FollowUpApiClient followUpApiClient;
    @Mock
    private CustomerApiClient customerApiClient;
    @Mock
    private AuditService auditService;
    @InjectMocks
    private FollowUpService followUpService;
    private static final String KEY="550e8400-e29b-41d4-a716-446655440000";

    @Test
    void shouldRejectBlankRetryKey(){

        assertThrows(
                IllegalArgumentException.class,
                () -> followUpService.retryFollowUpCreation(" ")
        );

        verifyNoInteractions(followUpApiClient);
    }

    @Test
    void shouldDelegateRetryWithOriginalKey(){

        FollowUpTask expected =
                mock(FollowUpTask.class);

        when(followUpApiClient.retryFollowUpCreation(KEY))
                .thenReturn(expected);

        FollowUpTask result =
                followUpService.retryFollowUpCreation(" " + KEY + " ");

        assertSame(expected, result);

        verify(followUpApiClient).retryFollowUpCreation(KEY);
    }

    @Test
    void shouldRejectInvalidTaskId(){

        assertThrows(
                IllegalArgumentException.class,
                () -> followUpService.getFollowUpTask(-1)
        );

        verifyNoInteractions(followUpApiClient);
    }

}
