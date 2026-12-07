package org.acme.service.languageDetector;
import io.quarkus.arc.All;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.acme.service.verifySyntax.VerifySyntax;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;


@ApplicationScoped
public class LanguageDetector {
    @Inject
    @All
    List<VerifySyntax> strategies;

    private record DetectionResult(String languageId, int score) {}

    public Optional<String> detect(String sourceCode) {
        if (sourceCode == null || sourceCode.isBlank()) {
            return Optional.empty();
        }

        String sample = sourceCode.length() > 5000
                ? sourceCode.substring(0, 5000)
                : sourceCode;

        return strategies.stream()
                .map(strategy -> new DetectionResult(strategy.languageId(), strategy.calculateScore(sample)))
                .filter(result -> result.score() > 0)
                .max(Comparator.comparingInt(DetectionResult::score))
                .map(DetectionResult::languageId);
    }
}
