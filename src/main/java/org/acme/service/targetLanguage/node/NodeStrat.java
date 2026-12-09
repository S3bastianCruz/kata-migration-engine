package org.acme.service.targetLanguage.node;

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
@Identifier("NODEJS")
public class NodeStrat extends AbstractLanguage {

    @Override
    public CodeBuilder createBuilder() { return CodeBuilder.forCStyle(); }

    @Override
    protected Map<String, String> operatorReplacements() {
        return Map.of("AND", "&&", "OR", "||", "NOT", "!", "TRUE", "true", "FALSE", "false");
    }

    @Override
    protected Set<String> reservedKeywords() {
        return Set.of("class", "function", "let", "const", "var", "return", "export", "import", "async", "await");
    }

    @Override
    protected boolean useCamelCase() { return true; }

    @Override
    public void emitFileHeader(CodeBuilder out, String programName) {
        out.appendComment("Transpilado automáticamente desde: " + programName);
        out.appendLine("export function execute() {");
        out.indent();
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
        out.dedent();
        out.appendLine("}");
    }

    @Override
    public void emitVariable(CodeBuilder out, String rawName, String rawType, String initialValue) {
        String name = sanitizeIdentifier(rawName);
        String val = (initialValue != null && !initialValue.isBlank()) ? normalizeExpression(initialValue) : defaultVal(rawType);
        out.appendLine("let " + name + " = " + val + ";");
    }

    @Override
    public void emitAssignment(CodeBuilder out, String rawVar, String rawExpr) {
        out.appendLine(sanitizeIdentifier(rawVar) + " = " + normalizeExpression(rawExpr) + ";");
    }

    @Override
    public void emitConditional(CodeBuilder out, String rawCond, List<CodeBlock> thenBlock, List<CodeBlock> elseBlock, Consumer<CodeBlock> nodeEmitter) {
        out.appendLine("if (" + normalizeExpression(rawCond) + ") {");
        out.block(() -> { if (thenBlock != null) thenBlock.forEach(nodeEmitter); });
        if (elseBlock != null && !elseBlock.isEmpty()) {
            out.appendLine("} else {");
            out.block(() -> elseBlock.forEach(nodeEmitter));
        }
        out.appendLine("}");
    }

    @Override
    public void emitPrint(CodeBuilder out, String rawExpr) {
        out.appendLine("console.log(" + normalizeExpression(rawExpr) + ");");
    }

    @Override
    public void emitConditionLoop(CodeBuilder out, String rawCond, List<CodeBlock> body, Consumer<CodeBlock> nodeEmitter) {
        out.appendLine("while (" + normalizeExpression(rawCond) + ") {");
        out.block(() -> {
            if (body != null) body.forEach(nodeEmitter);
        });
        out.appendLine("}");
    }

    @Override
    public void emitIterativeLoop(CodeBuilder out, String rawVar, String startExpr, String endExpr, boolean inclusive, List<CodeBlock> body, Consumer<CodeBlock> nodeEmitter) {
        String var = sanitizeIdentifier(rawVar);
        String op = inclusive ? "<=" : "<";
        out.appendLine("for (" + var + " = " + normalizeExpression(startExpr) + "; " + var + " " + op + " " + normalizeExpression(endExpr) + "; " + var + "++) {");
        out.block(() -> {
            if (body != null) body.forEach(nodeEmitter);
        });
        out.appendLine("}");
    }

    @Override
    public void emitInitialize(CodeBuilder out, String rawTarget, String rawExpr) {
        String target = sanitizeIdentifier(rawTarget);
        String expr = normalizeExpression(rawExpr);
        out.appendLine(target + " = " + expr + ";");
    }

    private String defaultVal(String rawType) {
        String u = rawType.toUpperCase().trim();
        if (u.equals("INTEGER") || u.startsWith("9") || u.equals("REAL") || u.equals("DOUBLE") || u.equals("CURRENCY")) return "0";
        if (u.equals("STRING") || u.startsWith("X") || u.startsWith("A")) return "\"\"";
        if (u.equals("BOOLEAN")) return "false";
        return "null";
    }
}
