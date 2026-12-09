package org.acme.service.targetLanguage;

import org.acme.service.builder.python.CodeBuilder;
import org.acme.utils.block.CodeBlock;

import java.util.List;
import java.util.function.Consumer;

public interface TargetLanguage {

    CodeBuilder createBuilder();

    void emitFileHeader(CodeBuilder out, String programName);
    void emitDeclarationsSection(CodeBuilder out, List<CodeBlock> declarations, Consumer<CodeBlock> nodeEmitter);
    void emitLogicSection(CodeBuilder out, List<CodeBlock> statements, Consumer<CodeBlock> nodeEmitter);
    void emitFileFooter(CodeBuilder out);

    void emitVariable(CodeBuilder out, String rawName, String rawType, String initialValue);
    void emitAssignment(CodeBuilder out, String rawVar, String rawExpr);
    void emitConditional(CodeBuilder out, String rawCond, List<CodeBlock> thenBlock, List<CodeBlock> elseBlock, Consumer<CodeBlock> nodeEmitter);
    void emitPrint(CodeBuilder out, String rawExpr);

    void emitConditionLoop(CodeBuilder out, String rawCond, List<CodeBlock> body, Consumer<CodeBlock> nodeEmitter);
    void emitIterativeLoop(CodeBuilder out, String rawVar, String startExpr, String endExpr, boolean inclusive, List<CodeBlock> body, Consumer<CodeBlock> nodeEmitter);
    void emitInitialize(CodeBuilder out, String rawTarget, String rawExpr);
}
