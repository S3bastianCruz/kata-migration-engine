package org.acme.model;


import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    private String comments;
    @JsonProperty("Logs")
    private String logs;
    @JsonProperty("Loops")
    private String loops;
    @JsonProperty("Assignments")
    private String assignments;
    @JsonProperty("TotalBlocks")
    private int totalBlocks;
    @JsonProperty("BlockCounts")
    @Builder.Default
    private Map<String, Integer> blockCounts = new HashMap<>();
    @JsonProperty("AppliedRules")
    @Builder.Default
    private List<String> appliedRules = new ArrayList<>();
    @JsonProperty("Errors")
    @Builder.Default
    private List<String> errors = new ArrayList<>();
}
