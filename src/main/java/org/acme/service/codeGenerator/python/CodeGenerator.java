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

        strategy.emitFileHeader(out, program.name());

        List<CodeBlock> declarations = program.statements().stream()
                .filter(node -> node instanceof VariableBlock)
                .toList();

        List<CodeBlock> executableStatements = program.statements().stream()
                .filter(node -> !(node instanceof VariableBlock))
                .toList();

        strategy.emitDeclarationsSection(out, declarations, decl -> emitNode(decl, out, strategy));
        strategy.emitLogicSection(out, executableStatements, stmt -> emitNode(stmt, out, strategy));

        strategy.emitFileFooter(out);
        return out.build();
    }

    private void emitNode(CodeBlock node, CodeBuilder out, TargetLanguage strategy) {
        switch (node) {
            case VariableBlock(var name, var dataType, var initialValue) ->
                    strategy.emitVariable(out, name, dataType, initialValue);

            case InitializeBlock(var variable, var expression) ->
                    strategy.emitAssignment(out, variable, expression);

            case ConditionalBlock(var condition, var thenBlock, var elseBlock) ->
                    strategy.emitConditional(out, condition, thenBlock, elseBlock, stmt -> emitNode(stmt, out, strategy));

            case PrintBlock(var expression) ->
                    strategy.emitPrint(out, expression);

            case ReservedBlock(var ignoredName, var stmts) ->
                    stmts.forEach(stmt -> emitNode(stmt, out, strategy));
        }
    }
}
