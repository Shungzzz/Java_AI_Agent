package org.start_up.approval;

import com.openai.models.responses.ResponseFunctionToolCall;

import java.util.Scanner;

public class ConsoleApprovalHandler implements ApprovalHandler{

    private final Scanner scanner;

    public ConsoleApprovalHandler(Scanner scanner) {
        this.scanner = scanner;
    }

    @Override
    public boolean approve(ResponseFunctionToolCall functionCall) {

        System.out.println();
        System.out.println("⚠ Approval Required");
        System.out.println("Tool: " + functionCall.name());
        System.out.println("Arguements: " + functionCall.arguments());
        System.out.print("Approve this action? (yes/no): ");

        String response= scanner.nextLine().trim();

        return response.equalsIgnoreCase("yes")
                || response.equalsIgnoreCase("y");
    }
}
