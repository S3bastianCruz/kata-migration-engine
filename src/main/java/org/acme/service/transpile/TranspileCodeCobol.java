package org.acme.service.transpile;

import io.smallrye.common.annotation.Identifier;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import org.acme.model.TranspileBodyResponse;
import org.acme.service.codeGenerator.python.CodeGenerator;
import org.acme.service.expressionsLexer.SortCobolCode;
import org.acme.service.parser.CobolParse;
import org.acme.service.reportGenerator.ReportGenerator;
import org.acme.service.targetLanguage.TargetLanguage;
import org.acme.utils.block.ReservedBlock;
import org.acme.utils.token.Cobol.CobolToken;

import java.util.List;

@ApplicationScoped
@Identifier("COBOL")
public class TranspileCodeCobol implements TranspileCode {
    @Inject
    SortCobolCode cobolCodeSorter;

    @Inject
    CodeGenerator codeGenerator;

    @Inject
    @Any
    Instance<TargetLanguage> strategies;

    @Override
    public TranspileBodyResponse parse(String sourceCode) {
        return parse(sourceCode, "PYTHON");
    }

    @Override
    public TranspileBodyResponse parse(String sourceCode, String targetLanguage) {
        TranspileBodyResponse response = new TranspileBodyResponse();
        ReportGenerator reportCollector = new ReportGenerator();
        List<CobolToken> blockCodeText = cobolCodeSorter.tokenize(sourceCode);
        CobolParse cobolParse = new CobolParse(blockCodeText, reportCollector);
        ReservedBlock ast = cobolParse.parseProgram();
        TargetLanguage selectedStrategy = resolveStrategy(targetLanguage);
        response.setParseResult(codeGenerator.generate(ast, selectedStrategy));
        response.setReport(reportCollector.buildReport());
        return response;
    }

    private TargetLanguage resolveStrategy(String targetLanguage) {
        String normalized = (targetLanguage == null || targetLanguage.isBlank())
                ? "PYTHON"
                : targetLanguage.trim().toUpperCase();

        var instance = strategies.select(Identifier.Literal.of(normalized));
        if (instance.isUnsatisfied()) {
            throw new IllegalArgumentException("Lenguaje destino no soportado: " + targetLanguage);
        }
        return instance.get();
    }
}
