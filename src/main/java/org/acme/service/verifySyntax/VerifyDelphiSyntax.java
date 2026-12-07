package org.acme.service.verifySyntax;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.regex.Pattern;

@ApplicationScoped
public class VerifyDelphiSyntax implements  VerifySyntax {
    private static final Pattern DELPHI_KEYWORDS = Pattern.compile(
            "(?i)(:=|\\b(PROGRAM|UNIT|IMPLEMENTATION|INTERFACE|BEGIN|WRITELN|READLN)\\b|\\bEND\\s*[.;]|:\\s*(INTEGER|STRING|BOOLEAN|REAL)\\b)"
    );

    @Override
    public String languageId() {
        return "DELPHI";
    }

    @Override
    public int calculateScore(String sampleCode) {
        int score = 0;
        var matcher = DELPHI_KEYWORDS.matcher(sampleCode);
        while (matcher.find()) {
            score += 2;
        }
        return score;
    }

}
