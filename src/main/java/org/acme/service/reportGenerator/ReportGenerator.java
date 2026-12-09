package org.acme.service.reportGenerator;

import org.acme.model.ParseReport;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReportGenerator {

    private final Map<String, Integer> blockCounts = new LinkedHashMap<>();
    private final List<String> appliedRules = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();

    private int varCount = 0;
    private int condCount = 0;
    private int loopCount = 0;
    private int assignCount = 0;
    private int logCount = 0;
    private int commentCount = 0;

    public void registerBlock(String blockType, String ruleDescription, int line) {
        blockCounts.merge(blockType, 1, Integer::sum);
        appliedRules.add(String.format("[Línea %d] %s: %s", line, blockType, ruleDescription));

        switch (blockType) {
            case "VariableBlock" -> varCount++;
            case "ConditionalBlock" -> condCount++;
            case "WhileBlock", "ForBlock" -> loopCount++;
            case "InitializeBlock" -> assignCount++;
            case "PrintBlock" -> logCount++;
        }
    }

    public void registerComment(int line) {
        commentCount++;
        appliedRules.add(String.format("[Línea %d] Comment: Comentario detectado y preservado/omitido según regla", line));
    }

    public void addError(String message, int line, int column) {
        errors.add(String.format("Línea %d, Columna %d: %s", line, column, message));
    }

    public ParseReport buildReport() {
        int totalBlocks = blockCounts.values().stream().mapToInt(Integer::intValue).sum();

        return ParseReport.builder()
                .variables("Variables declaradas: " + varCount)
                .conditionals("Condicionales (IF/ELSE): " + condCount)
                .loops("Ciclos (WHILE/FOR/PERFORM): " + loopCount)
                .assignments("Asignaciones/Cálculos: " + assignCount)
                .logs("Instrucciones de salida (WriteLn/DISPLAY): " + logCount)
                .comments("Comentarios detectados: " + commentCount)
                .totalBlocks(totalBlocks)
                .blockCounts(blockCounts)
                .appliedRules(appliedRules)
                .errors(errors)
                .build();
    }
}
