package org.acme.service.transpile;

import org.acme.model.TranspileBodyResponse;

public interface TranspileCode {
    TranspileBodyResponse parse(String sourceCode);
    TranspileBodyResponse parse(String sourceCode, String targetLanguage);
}
