package org.acme.service.verifySyntax;

public interface VerifySyntax {
    String languageId();
    int calculateScore(String sampleCode);
}
