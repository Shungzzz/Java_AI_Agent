package org.start_up.approval;

import com.openai.models.responses.ResponseFunctionToolCall;

public interface ApprovalHandler {

    boolean approve(ResponseFunctionToolCall functionCall);
}
