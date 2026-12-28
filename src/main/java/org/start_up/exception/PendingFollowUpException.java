package org.start_up.exception;

public class PendingFollowUpException extends RuntimeException{

    private final String idempotencyKey;

    public PendingFollowUpException(String idempotencyKey, Throwable cause) {
        super("Follow-up creation requires verification.", cause);
        this.idempotencyKey = idempotencyKey;

    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }
}
