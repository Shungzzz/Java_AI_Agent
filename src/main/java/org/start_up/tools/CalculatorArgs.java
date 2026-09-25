package org.start_up.tools;
import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("calculator")
@JsonClassDescription("Performs basic arithmetic using two numbers.")
public class CalculatorArgs {

    @JsonPropertyDescription("The first number.")
    public double firstNum;

    @JsonPropertyDescription("The arithmetic operations: add, subtract, multiply or divide.")
    public String operation;

    @JsonPropertyDescription("The second number.")
    public double secondNum;
}
