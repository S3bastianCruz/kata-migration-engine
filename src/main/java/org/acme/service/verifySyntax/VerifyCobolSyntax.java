package org.acme.service.verifySyntax;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.regex.Pattern;

@ApplicationScoped
public class VerifyCobolSyntax implements VerifySyntax {
    private static final Pattern COBOL_KEYWORDS = Pattern.compile(
            "(?i)\\b(IDENTIFICATION\\s+DIVISION|PROCEDURE\\s+DIVISION|DATA\\s+DIVISION|WORKING-STORAGE\\s+SECTION|PROGRAM-ID|PIC\\s+[9XAV]|END-IF|PERFORM\\s+UNTIL)\\b"
    );

    @Override
    public String languageId() {
        return "COBOL";
    }

    @Override
    public int calculateScore(String sampleCode) {
        int score = 0;
        var matcher = COBOL_KEYWORDS.matcher(sampleCode);
        while (matcher.find()) {
            score += 2;
        }
        boolean hasCol7Comment = sampleCode.lines()
                .limit(30)
                .anyMatch(line -> line.length() >= 7 && line.charAt(6) == '*');
        if (hasCol7Comment) {
            score += 3;
        }
        return score;
    }
}
