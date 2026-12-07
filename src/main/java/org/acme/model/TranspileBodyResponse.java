package org.acme.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TranspileBodyResponse {
    @JsonProperty("ParseResult")
    private String parseResult;
    @JsonProperty("Report")
    private ParseReport report;
}
