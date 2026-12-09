package org.acme.service.transpile;

import io.smallrye.common.annotation.Identifier;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import org.acme.model.TranspileBodyResponse;
import org.acme.service.codeGenerator.python.CodeGenerator;
import org.acme.service.expressionsLexer.SortDelphiCode;
import org.acme.service.parser.DelphiParse;
import org.acme.service.reportGenerator.ReportGenerator;
import org.acme.utils.block.ReservedBlock;
import org.acme.utils.token.Token;
import org.acme.service.targetLanguage.*;

import java.util.List;

@ApplicationScoped
@Identifier("DELPHI")
public class TranspileCodeDelphi implements TranspileCode{

    @Inject
    SortDelphiCode delphiCodeSorter;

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
        List<Token> blockCodeText = delphiCodeSorter.tokenize(sourceCode);
        DelphiParse delphiParse = new DelphiParse(blockCodeText, reportCollector);
        ReservedBlock ast = delphiParse.parseProgram();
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
