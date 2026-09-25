package org.start_up.tools;
import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonTypeName;

@JsonTypeName("cuurent_date")
@JsonClassDescription("Retirns the current local date.")
public class CurrentDateArgs {

    @JsonPropertyDescription("The date request, normally 'today'.")
    public String request;
}
