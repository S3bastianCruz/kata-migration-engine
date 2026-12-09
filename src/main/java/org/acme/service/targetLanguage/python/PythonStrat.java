package org.acme.service.targetLanguage.python;

import io.smallrye.common.annotation.Identifier;
import jakarta.enterprise.context.ApplicationScoped;
import org.acme.service.builder.python.CodeBuilder;
import org.acme.service.targetLanguage.AbstractLanguage;
import org.acme.utils.block.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

@ApplicationScoped
@Identifier("PYTHON")
public class PythonStrat extends AbstractLanguage {

    @Override
    public CodeBuilder createBuilder() {
        return CodeBuilder.forPython();
    }

    @Override
    protected Map<String, String> operatorReplacements() {
        return Map.of(
                "AND", "and",
                "OR", "or",
                "NOT", "not",
                "TRUE", "True",
                "FALSE", "False"
        );
    }

    @Override
    protected Set<String> reservedKeywords() {
        return Set.of(
                "class", "def", "from", "import", "pass",
                "global", "lambda", "return", "yield"
        );
    }

    @Override
    protected boolean useCamelCase() {
        return false;
    }

    @Override
    protected String sanitizeIdentifier(String rawName) {
        String clean = rawName.trim()
                .replace("-", "_")
                .toLowerCase();
        return reservedKeywords().contains(clean) ? clean + "_var" : clean;
    }

    @Override
    public void emitFileHeader(CodeBuilder out, String programName) {
        out.appendComment("Transpilado automáticamente desde: " + programName);
        out.appendBlankLine();
    }

    @Override
    public void emitDeclarationsSection(CodeBuilder out, List<CodeBlock> declarations, Consumer<CodeBlock> nodeEmitter) {
        if (!declarations.isEmpty()) {
            out.appendComment("Declaración e inicialización de variables");
            declarations.forEach(nodeEmitter);
            out.appendBlankLine();
        }
    }

    @Override
    public void emitLogicSection(CodeBuilder out, List<CodeBlock> statements, Consumer<CodeBlock> nodeEmitter) {
        if (!statements.isEmpty()) {
            out.appendComment("Lógica principal");
            statements.forEach(nodeEmitter);
        }
    }

    @Override
    public void emitFileFooter(CodeBuilder out) {
    }

    @Override
    public void emitVariable(CodeBuilder out, String rawName, String rawType, String initialValue) {
        String pyName = sanitizeIdentifier(rawName);
        String pyType = mapType(rawType);
        String value = (initialValue != null && !initialValue.isBlank())
                ? normalizeExpression(initialValue)
                : defaultVal(pyType);

        out.appendLine(pyName + ": " + pyType + " = " + value);
    }

    @Override
    public void emitAssignment(CodeBuilder out, String rawVar, String rawExpr) {
        out.appendLine(sanitizeIdentifier(rawVar) + " = " + normalizeExpression(rawExpr));
    }

    @Override
    public void emitConditional(CodeBuilder out, String rawCond, List<CodeBlock> thenBlock, List<CodeBlock> elseBlock, Consumer<CodeBlock> nodeEmitter) {
        out.appendLine("if " + normalizeExpression(rawCond) + ":");

        out.block(() -> {
            if (thenBlock == null || thenBlock.isEmpty()) {
                out.appendLine("pass");
            } else {
                thenBlock.forEach(nodeEmitter);
            }
        });

        if (elseBlock != null && !elseBlock.isEmpty()) {
            out.appendLine("else:");
            out.block(() -> elseBlock.forEach(nodeEmitter));
        }
    }

    @Override
    public void emitPrint(CodeBuilder out, String rawExpr) {
        out.appendLine("print(" + normalizeExpression(rawExpr) + ")");
    }

    @Override
    public void emitConditionLoop(CodeBuilder out, String rawCond, List<CodeBlock> body, Consumer<CodeBlock> nodeEmitter) {
        out.appendLine("while " + normalizeExpression(rawCond) + ":");
        out.block(() -> {
            if (body == null || body.isEmpty()) {
                out.appendLine("pass");
            } else {
                body.forEach(nodeEmitter);
            }
        });
    }

    @Override
    public void emitIterativeLoop(CodeBuilder out, String rawVar, String startExpr, String endExpr, boolean inclusive, List<CodeBlock> body, Consumer<CodeBlock> nodeEmitter) {
        String var = sanitizeIdentifier(rawVar);
        String start = normalizeExpression(startExpr);
        String end = normalizeExpression(endExpr) + (inclusive ? " + 1" : "");

        out.appendLine("for " + var + " in range(" + start + ", " + end + "):");
        out.block(() -> {
            if (body == null || body.isEmpty()) {
                out.appendLine("pass");
            } else {
                body.forEach(nodeEmitter);
            }
        });
    }

    @Override
    public void emitInitialize(CodeBuilder out, String rawTarget, String rawExpr) {
        String target = sanitizeIdentifier(rawTarget);
        String expr = normalizeExpression(rawExpr);
        out.appendLine(target + " = " + expr);
    }

    private String mapType(String rawType) {
        String upper = rawType.toUpperCase().trim();
        if (upper.equals("INTEGER") || upper.startsWith("9")) {
            return upper.contains("V") ? "float" : "int";
        }
        if (upper.equals("REAL") || upper.equals("DOUBLE") || upper.equals("CURRENCY")) {
            return "float";
        }
        if (upper.equals("STRING") || upper.startsWith("X") || upper.startsWith("A")) {
            return "str";
        }
        if (upper.equals("BOOLEAN")) {
            return "bool";
        }
        return "object";
    }

    private String defaultVal(String pyType) {
        return switch (pyType) {
            case "int" -> "0";
            case "float" -> "0.0";
            case "str" -> "\"\"";
            case "bool" -> "False";
            default -> "None";
        };
    }
}
