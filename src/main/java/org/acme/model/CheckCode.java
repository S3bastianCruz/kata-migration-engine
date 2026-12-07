package org.acme.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Optional;


@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class CheckCode {
    @JsonProperty("Syntax")
    private Boolean  checkSyntax;
    @JsonProperty("Language")
    private Optional<String> language;
}
