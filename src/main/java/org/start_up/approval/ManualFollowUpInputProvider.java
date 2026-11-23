package org.start_up.approval;

import org.start_up.model.ManualFollowUpRequest;

import java.util.Optional;

public interface ManualFollowUpInputProvider {

    Optional<ManualFollowUpRequest> collect(long customerId);
}
