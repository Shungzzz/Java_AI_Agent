package org.start_up.tools;
import com.openai.models.responses.ResponseFunctionToolCall;

public class CalculatorTool implements Tool{

    @Override
    public String getName() {
        return "calculator";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return CalculatorArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        CalculatorArgs args= functionCall.arguments(CalculatorArgs.class);
        return calculate(args);
    }

    public double calculate(CalculatorArgs args){
        return switch (args.operation.toLowerCase()){
            case "add" -> args.firstNum + args.secondNum;
            case "subtract" -> args.firstNum - args.secondNum;
            case "multiply" -> args.firstNum * args.secondNum;
            case "divide" -> {
                if (args.secondNum == 0){
                    throw new ArithmeticException("Cannot divide by zero.");
                }
                yield args.firstNum / args.secondNum;
            }
            default -> throw new IllegalArgumentException("Unknown operation:" + args.operation);
        };
    }
}
