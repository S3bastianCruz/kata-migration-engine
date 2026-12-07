package org.acme.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TranspileBody extends ValidateBody{
    @JsonProperty("Language")
    private String language;
    @JsonProperty("TargetLanguage")
    private String targetLanguage;
}
