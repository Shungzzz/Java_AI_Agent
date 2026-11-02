package org.start_up.evaluations;

import java.util.List;

public class ToolSelectionEvaluation {
    record TestCase(String request, String expectedTool){}

    static String chooseTool(String request){
        String text= request.toLowerCase();

        if (text.contains("id")){
            return "customer_lookup";
        }

        if (text.contains("email") || text.contains("status")){
            return "customer_search";
        }

        return "none";
    }

    public static void main(String[] args){
        List<TestCase> cases= List.of(
                new TestCase("Find the customer with ID 4",
                        "customer_lookup"),
                new TestCase("Find customer by email",
                                "customer_search"),
                new TestCase("Show all customers with status active",
                                "customer_search")
        );

        int passed= 0;

        for (TestCase test: cases){
            String actualTool= chooseTool(test.request());
            boolean correct= actualTool.equals(test.expectedTool());

            System.out.printf(
                    "%s | expected= %s | actual= %s%n",
                    correct ? "PASS" : "FAIL",
                    test.expectedTool(),
                    actualTool
            );

            if (correct){
                passed++;
            }
        }

        double score= (double) passed / cases.size() * 100;
        System.out.printf("Tool selection score: %.0f%%%n", score);
    }
}
