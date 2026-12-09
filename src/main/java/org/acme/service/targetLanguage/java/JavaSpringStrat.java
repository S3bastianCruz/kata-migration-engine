package org.acme.service.targetLanguage.java;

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
@Identifier("SPRING_BOOT")
public class JavaSpringStrat extends AbstractLanguage {

    @Override
    public CodeBuilder createBuilder() { return CodeBuilder.forCStyle(); }

    @Override
    protected Map<String, String> operatorReplacements() {
        return Map.of("AND", "&&", "OR", "||", "NOT", "!", "TRUE", "true", "FALSE", "false");
    }

    @Override
    protected Set<String> reservedKeywords() {
        return Set.of("class", "public", "private", "void", "int", "double", "return", "new", "package");
    }

    @Override
    protected boolean useCamelCase() { return true; }

    @Override
    public void emitFileHeader(CodeBuilder out, String programName) {
        String className = toPascalCase(programName) + "Service";
        out.appendComment("Transpilado automáticamente desde: " + programName);
        out.appendLine("package com.migracion.service;").appendBlankLine();
        out.appendLine("import org.springframework.stereotype.Service;");
        out.appendLine("import lombok.extern.slf4j.Slf4j;").appendBlankLine();
        out.appendLine("@Slf4j");
        out.appendLine("@Service");
        out.appendLine("public class " + className + " {");
        out.indent();
    }

    @Override
    public void emitDeclarationsSection(CodeBuilder out, List<CodeBlock> declarations, Consumer<CodeBlock> nodeEmitter) {
        if (!declarations.isEmpty()) {
            out.appendComment("Estado / Variables de trabajo");
            declarations.forEach(nodeEmitter);
            out.appendBlankLine();
        }
    }

    @Override
    public void emitLogicSection(CodeBuilder out, List<CodeBlock> statements, Consumer<CodeBlock> nodeEmitter) {
        out.appendLine("public void execute() {");
        out.block(() -> {
            if (statements != null) statements.forEach(nodeEmitter);
        });
        out.appendLine("}");
    }

    @Override
    public void emitFileFooter(CodeBuilder out) {
        out.dedent();
        out.appendLine("}");
    }

    @Override
    public void emitVariable(CodeBuilder out, String rawName, String rawType, String initialValue) {
        String name = sanitizeIdentifier(rawName);
        String type = mapType(rawType);
        String val = (initialValue != null && !initialValue.isBlank()) ? normalizeExpression(initialValue) : defaultVal(type);
        out.appendLine("private " + type + " " + name + " = " + val + ";");
    }

    @Override
    public void emitAssignment(CodeBuilder out, String rawVar, String rawExpr) {
        out.appendLine("this." + sanitizeIdentifier(rawVar) + " = " + normalizeExpression(rawExpr) + ";");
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
        out.appendLine("log.info(String.valueOf(" + normalizeExpression(rawExpr) + "));");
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
        String var = "this." + sanitizeIdentifier(rawVar);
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

    private String toPascalCase(String raw) {
        String camel = sanitizeIdentifier(raw);
        return Character.toUpperCase(camel.charAt(0)) + camel.substring(1);
    }

    private String mapType(String rawType) {
        String u = rawType.toUpperCase().trim();
        if (u.equals("INTEGER") || (u.startsWith("9") && !u.contains("V"))) return "int";
        if (u.startsWith("9") || u.equals("REAL") || u.equals("DOUBLE") || u.equals("CURRENCY")) return "double";
        if (u.equals("STRING") || u.startsWith("X") || u.startsWith("A")) return "String";
        if (u.equals("BOOLEAN")) return "boolean";
        return "Object";
    }

    private String defaultVal(String javaType) {
        return switch (javaType) {
            case "int" -> "0";
            case "double" -> "0.0";
            case "String" -> "\"\"";
            case "boolean" -> "false";
            default -> "null";
        };
    }
}
