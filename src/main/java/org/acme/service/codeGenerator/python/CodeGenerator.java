package org.acme.service.codeGenerator.python;

import jakarta.enterprise.context.ApplicationScoped;
import org.acme.service.targetLanguage.python.PythonStrat;
import org.acme.utils.block.*;
import org.acme.service.builder.python.CodeBuilder;
import org.acme.service.targetLanguage.*;

import java.util.List;

@ApplicationScoped
public class CodeGenerator {

    public String generate(ReservedBlock program) {
        return generate(program, new PythonStrat());
    }

    public String generate(ReservedBlock program, TargetLanguage strategy) {

        CodeBuilder out = strategy.createBuilder();

        boolean isSnippet = "DelphiSnippet".equalsIgnoreCase(program.name())
                || "COBOL-SNIPPET".equalsIgnoreCase(program.name());

        if (isSnippet) {
            program.statements().forEach(stmt -> emitNode(stmt, out, strategy));
            return out.build();
        }

        List<CodeBlock> declarations = program.statements().stream()
                .filter(node -> node instanceof VariableBlock)
                .toList();

        List<CodeBlock> executableStatements = program.statements().stream()
                .filter(node -> !(node instanceof VariableBlock))
                .toList();

        strategy.emitFileHeader(out, program.name());
        strategy.emitDeclarationsSection(out, declarations, stmt -> emitNode(stmt, out, strategy));
        strategy.emitLogicSection(out, executableStatements, stmt -> emitNode(stmt, out, strategy));
        strategy.emitFileFooter(out);

        return out.build();
    }

    private void emitNode(CodeBlock node, CodeBuilder out, TargetLanguage strategy) {
        switch (node) {
            case ReservedBlock(var ignoredName, var stmts) ->
                    stmts.forEach(stmt -> emitNode(stmt, out, strategy));

            case VariableBlock(var name, var dataType, var initialValue) ->
                    strategy.emitVariable(out, name, dataType, initialValue);

            case InitializeBlock(var target, var expr) ->
                    strategy.emitInitialize(out, target, expr);

            case ConditionalBlock(var condition, var thenBranch, var elseBranch) ->
                    strategy.emitConditional(
                            out,
                            condition,
                            thenBranch,
                            elseBranch,
                            stmt -> emitNode(stmt, out, strategy)
                    );

            case ConditionalLoopBlock(var condition, var body) ->
                    strategy.emitConditionLoop(
                            out,
                            condition,
                            body,
                            stmt -> emitNode(stmt, out, strategy)
                    );

            case IterativeLoopBlock(var iterVar, var start, var end, var inclusive, var body) ->
                    strategy.emitIterativeLoop(
                            out,
                            iterVar,
                            start,
                            end,
                            inclusive,
                            body,
                            stmt -> emitNode(stmt, out, strategy)
                    );

            case PrintBlock(var expr) ->
                    strategy.emitPrint(out, expr);
        }
    }
}
