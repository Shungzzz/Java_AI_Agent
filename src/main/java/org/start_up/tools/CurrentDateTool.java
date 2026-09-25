package org.start_up.tools;

import com.openai.models.responses.ResponseFunctionToolCall;
import java.time.LocalDate;
import java.time.ZoneId;

public class CurrentDateTool implements Tool{
    @Override
    public String getName() {
        return "cuurent_date";
    }

    @Override
    public Class<?> getArgumentsClass() {
        return CurrentDateArgs.class;
    }

    @Override
    public Object execute(ResponseFunctionToolCall functionCall) {

        //Parse the arguements even though this tool
        //currently has no fields.
        functionCall.arguments(CurrentDateArgs.class);
        LocalDate today= LocalDate.now(ZoneId.systemDefault());

        return new CurrentDateResult(
                today.toString(),
                today.getYear(),
                today.getMonthValue(),
                today.getDayOfMonth()
        );
    }

    public record CurrentDateResult(String isoDate, int year, int month, int day){
    }
}
