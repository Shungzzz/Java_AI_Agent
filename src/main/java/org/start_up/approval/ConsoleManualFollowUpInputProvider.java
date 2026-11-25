package org.start_up.approval;

import org.start_up.model.AttentionSeverity;
import org.start_up.model.ManualFollowUpRequest;
import org.start_up.model.RecommendedAction;

import java.util.Optional;
import java.util.Scanner;

public class ConsoleManualFollowUpInputProvider implements ManualFollowUpInputProvider {

    private final Scanner scanner;

    public ConsoleManualFollowUpInputProvider(Scanner scanner) {
        this.scanner = scanner;
    }

    @Override
    public Optional<ManualFollowUpRequest> collect(long customerId) {

        System.out.println();
        System.out.println(
                "Manual follow-up for customer "
                + customerId
        );

        //Reason
        String reason;

        do {

            System.out.print("Enter follow-up reason: ");
            reason= scanner.nextLine().trim();

        }while (reason.isBlank());

        //Severity
        AttentionSeverity severity= null;

        while (severity == null){

            System.out.print(
                    "Enter Severity"
                    + "(LOW/MEDIUM/HIGH):"
            );

            String input= scanner.nextLine().trim().toUpperCase();

            try {
               severity= AttentionSeverity.valueOf(input);
            }catch (IllegalArgumentException e){
                System.out.println(
                        "Invalid severity. "
                        + "Enter LOW, MEDIUM or HIGH."
                );
            }
        }

        //Recommended Action
        RecommendedAction action= null;

        while (action == null){

            System.out.print(
                    "Enter recommended action "
                    +"(MONITOR/FOLLOW_UP/MANUAL_REVIEW):"
            );

            String input= scanner.nextLine().trim().toUpperCase().replace(" ","_");

            try{

                action= RecommendedAction.valueOf(input);
            }catch (IllegalArgumentException e){
                System.out.println(
                        "Invalid action. Enter "
                        +"MONITOR, FOLLOW_UP "
                        +" or MANUAL_REVIEW."
                );
            }
        }

        ManualFollowUpRequest request = new ManualFollowUpRequest(
                customerId,
                reason,
                severity,
                action
        );

        //Final human confirmation

        System.out.println();
        System.out.println("Review follow-up:");

        System.out.println("Customer: " + request.customerId());
        System.out.println("Reason: " + request.reason());
        System.out.println("Recommended Action: " + request.recommendedAction());
        System.out.println("Create this follow-up? (yes/no): ");

        String confirmation= scanner.nextLine().trim();

        if (!confirmation.equalsIgnoreCase("yes") && !confirmation.equalsIgnoreCase("y")){
            return Optional.empty();
        }

        return Optional.of(request);
    }
}
