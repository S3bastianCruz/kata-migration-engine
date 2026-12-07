package org.acme.model;


import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class ParseReport {
    @JsonProperty("Conditionals")
    private String conditionals;
    @JsonProperty("Variables")
    private String variables;
    @JsonProperty("Comments")
    private String Comments;
    @JsonProperty("Logs")
    private String logs;
    @JsonProperty("Errors")
    private List<String> Errors;
}
