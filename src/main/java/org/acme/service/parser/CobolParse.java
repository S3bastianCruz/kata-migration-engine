package org.acme.service.parser;

import org.acme.Exception.SyntaxException;
import org.acme.service.reportGenerator.ReportGenerator;
import org.acme.utils.token.Cobol.*;
import org.acme.utils.block.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class CobolParse {


    private final List<CobolToken> tokens;
    private final ReportGenerator report;
    private int current = 0;

    private static final Set<CobolSyntax> STATEMENT_STARTERS = Set.of(
            CobolSyntax.MOVE, CobolSyntax.COMPUTE,
            CobolSyntax.ADD, CobolSyntax.SUBTRACT,
            CobolSyntax.DISPLAY, CobolSyntax.IF,
            CobolSyntax.PERFORM, CobolSyntax.STOP
    );

    public CobolParse(List<CobolToken> tokens, ReportGenerator report) {
        this.tokens = tokens;
        this.report = report;
    }

    public ReservedBlock parseProgram() {
        String programName = "COBOL-SNIPPET";
        int startLine = peek().line();

        if (match(CobolSyntax.IDENTIFICATION)) {
            consume(CobolSyntax.DIVISION, "Se esperaba 'DIVISION'");
            consume(CobolSyntax.DOT, "Se esperaba '.' después de IDENTIFICATION DIVISION");

            if (match(CobolSyntax.PROGRAM_ID)) {
                consume(CobolSyntax.DOT, "Se esperaba '.' después de PROGRAM-ID");
                CobolToken progName = consume(CobolSyntax.IDENTIFIER, "Se esperaba el nombre del programa");
                programName = progName.lexeme();
                consume(CobolSyntax.DOT, "Se esperaba '.' después del nombre del programa");
            }
            report.registerBlock("ReservedBlock", "Programa COBOL '" + programName + "' identificado", startLine);
        } else {
            report.registerBlock("ReservedBlock", "Fragmento parcial de código COBOL identificado", startLine);
        }

        List<CodeBlock> statements = new ArrayList<>();

        if (match(CobolSyntax.DATA)) {
            consume(CobolSyntax.DIVISION, "Se esperaba 'DIVISION' después de DATA");
            consume(CobolSyntax.DOT, "Se esperaba '.' después de DATA DIVISION");

            if (match(CobolSyntax.WORKING_STORAGE)) {
                consume(CobolSyntax.SECTION, "Se esperaba 'SECTION'");
                consume(CobolSyntax.DOT, "Se esperaba '.' después de WORKING-STORAGE SECTION");
                statements.addAll(parseWorkingStorage());
            }
        }

        if (match(CobolSyntax.PROCEDURE)) {
            consume(CobolSyntax.DIVISION, "Se esperaba 'DIVISION' después de PROCEDURE");
            consume(CobolSyntax.DOT, "Se esperaba '.' después de PROCEDURE DIVISION");
        }

        statements.addAll(parseStatementList(Set.of(CobolSyntax.EOF)));
        return new ReservedBlock(programName, statements);
    }

    private List<CodeBlock> parseWorkingStorage() {
        List<CodeBlock> declarations = new ArrayList<>();

        while (check(CobolSyntax.NUMBER_LITERAL)) {
            try {
                advance();
                CobolToken varName = consume(CobolSyntax.IDENTIFIER, "Se esperaba el nombre de la variable");

                String picType = "STRING";
                if (match(CobolSyntax.PIC)) {
                    picType = parsePicClause();
                }

                String initialValue = null;
                if (match(CobolSyntax.VALUE)) {
                    initialValue = parseInitialValue();
                }

                consume(CobolSyntax.DOT, "Se esperaba '.' al finalizar la declaración de " + varName.lexeme());
                declarations.add(new VariableBlock(varName.lexeme(), picType, initialValue));

                report.registerBlock(
                        "VariableBlock",
                        "Variable WORKING-STORAGE '" + varName.lexeme() + "' (PIC " + picType + ")",
                        varName.line()
                );
            } catch (SyntaxException ex) {
                report.addError(ex.getMessage(), ex.getLine(), ex.getColumn());
                synchronize();
            }
        }
        return declarations;
    }

    private String parsePicClause() {
        StringBuilder pic = new StringBuilder();
        while (!check(CobolSyntax.VALUE) && !check(CobolSyntax.DOT) && !isAtEnd()) {
            pic.append(advance().lexeme());
        }
        if (pic.isEmpty()) {
            CobolToken t = peek();
            throw new SyntaxException("Cláusula PIC vacía o inválida", t.line(), t.column());
        }
        return pic.toString();
    }

    private String parseInitialValue() {
        CobolToken val = advance();
        return switch (val.type()) {
            case ZERO -> "0";
            case SPACE -> "\"\"";
            case TRUE -> "TRUE";
            case FALSE -> "FALSE";
            case NUMBER_LITERAL, STRING_LITERAL -> val.lexeme();
            default -> throw new SyntaxException("Valor inicial no válido en VALUE: " + val.lexeme(), val.line(), val.column());
        };
    }

    private List<CodeBlock> parseStatementList(Set<CobolSyntax> stopTokens) {
        List<CodeBlock> list = new ArrayList<>();

        while (!isAtEnd() && !stopTokens.contains(peek().type())) {
            if (match(CobolSyntax.DOT)) {
                continue;
            }
            if (match(CobolSyntax.STOP)) {
                consume(CobolSyntax.RUN, "Se esperaba 'RUN' después de 'STOP'");
                match(CobolSyntax.DOT);
                break;
            }
            try {
                list.add(parseStatement());
            } catch (SyntaxException ex) {
                report.addError(ex.getMessage(), ex.getLine(), ex.getColumn());
                synchronize();
            }
        }
        return list;
    }

    private CodeBlock parseStatement() {
        if (match(CobolSyntax.MOVE)) return parseMove();
        if (match(CobolSyntax.COMPUTE)) return parseCompute();
        if (match(CobolSyntax.ADD)) return parseAdd();
        if (match(CobolSyntax.SUBTRACT)) return parseSubtract();
        if (match(CobolSyntax.DISPLAY)) return parseDisplay();
        if (match(CobolSyntax.IF)) return parseIf();
        if (match(CobolSyntax.PERFORM)) return parsePerform();

        CobolToken unexpected = peek();
        throw new SyntaxException("Sentencia COBOL no soportada: '" + unexpected.lexeme() + "'", unexpected.line(), unexpected.column());
    }

    private CodeBlock parseMove() {
        CobolToken moveToken = tokens.get(current - 1);
        String valueExpr = parseExpressionUntil(Set.of(CobolSyntax.TO));
        consume(CobolSyntax.TO, "Se esperaba 'TO' en la sentencia MOVE");
        CobolToken target = consume(CobolSyntax.IDENTIFIER, "Se esperaba variable destino después de TO");
        match(CobolSyntax.DOT);

        report.registerBlock("InitializeBlock", "Asignación MOVE hacia '" + target.lexeme() + "'", moveToken.line());
        return new InitializeBlock(target.lexeme(), valueExpr);
    }

    private CodeBlock parseCompute() {
        CobolToken computeToken = tokens.get(current - 1);
        CobolToken target = consume(CobolSyntax.IDENTIFIER, "Se esperaba variable destino después de COMPUTE");
        consume(CobolSyntax.EQUALS, "Se esperaba '=' en COMPUTE");
        String expr = parseExpressionUntil(endOfStatementStops());
        match(CobolSyntax.DOT);

        report.registerBlock("InitializeBlock", "Cálculo aritmético COMPUTE sobre '" + target.lexeme() + "'", computeToken.line());
        return new InitializeBlock(target.lexeme(), expr);
    }

    private CodeBlock parseAdd() {
        CobolToken addToken = tokens.get(current - 1);
        String addend = parseExpressionUntil(Set.of(CobolSyntax.TO));
        consume(CobolSyntax.TO, "Se esperaba 'TO' en sentencia ADD");
        CobolToken target = consume(CobolSyntax.IDENTIFIER, "Se esperaba variable destino en ADD");
        match(CobolSyntax.DOT);

        report.registerBlock("InitializeBlock", "Operación ADD sobre '" + target.lexeme() + "'", addToken.line());
        return new InitializeBlock(target.lexeme(), target.lexeme() + " + " + addend);
    }

    private CodeBlock parseSubtract() {
        CobolToken subToken = tokens.get(current - 1);
        String subtrahend = parseExpressionUntil(Set.of(CobolSyntax.FROM));
        consume(CobolSyntax.FROM, "Se esperaba 'FROM' en sentencia SUBTRACT");
        CobolToken target = consume(CobolSyntax.IDENTIFIER, "Se esperaba variable destino en SUBTRACT");
        match(CobolSyntax.DOT);

        report.registerBlock("InitializeBlock", "Operación SUBTRACT sobre '" + target.lexeme() + "'", subToken.line());
        return new InitializeBlock(target.lexeme(), target.lexeme() + " - " + subtrahend);
    }

    private CodeBlock parseDisplay() {
        CobolToken displayToken = tokens.get(current - 1);
        String expr = parseExpressionUntil(endOfStatementStops());
        match(CobolSyntax.DOT);

        report.registerBlock("PrintBlock", "Salida estándar DISPLAY", displayToken.line());
        return new PrintBlock(expr);
    }

    private CodeBlock parseIf() {
        CobolToken ifToken = tokens.get(current - 1);
        String condition = parseExpressionUntil(Set.of(
                CobolSyntax.THEN, CobolSyntax.MOVE, CobolSyntax.COMPUTE,
                CobolSyntax.ADD, CobolSyntax.SUBTRACT, CobolSyntax.DISPLAY,
                CobolSyntax.IF, CobolSyntax.PERFORM
        ));
        match(CobolSyntax.THEN);

        List<CodeBlock> thenBranch = parseStatementList(Set.of(CobolSyntax.ELSE, CobolSyntax.END_IF, CobolSyntax.DOT));
        List<CodeBlock> elseBranch = List.of();
        boolean hasElse = false;
        if (match(CobolSyntax.ELSE)) {
            hasElse = true;
            elseBranch = parseStatementList(Set.of(CobolSyntax.END_IF, CobolSyntax.DOT));
        }
        if (!match(CobolSyntax.END_IF)) {
            consume(CobolSyntax.DOT, "Se esperaba 'END-IF' o '.' cerrando el bloque IF");
        } else {
            match(CobolSyntax.DOT);
        }
        report.registerBlock(
                "ConditionalBlock",
                hasElse ? "Estructura condicional IF-ELSE" : "Estructura condicional IF",
                ifToken.line()
        );
        return new ConditionalBlock(condition, thenBranch, elseBranch);
    }
    private CodeBlock parsePerform() {
        CobolToken performToken = tokens.get(current - 1);
        if (match(CobolSyntax.VARYING)) {
            CobolToken iterVar = consume(CobolSyntax.IDENTIFIER, "Se esperaba variable iteradora después de VARYING");
            consume(CobolSyntax.FROM, "Se esperaba 'FROM' en PERFORM VARYING");
            String startExpr = parseExpressionUntil(Set.of(CobolSyntax.BY));
            consume(CobolSyntax.BY, "Se esperaba 'BY' en PERFORM VARYING");
            parseExpressionUntil(Set.of(CobolSyntax.UNTIL));
            consume(CobolSyntax.UNTIL, "Se esperaba 'UNTIL' en PERFORM VARYING");
            consume(CobolSyntax.IDENTIFIER, "Se esperaba variable en condición UNTIL");
            boolean inclusive = match(CobolSyntax.GREATER);
            if (!inclusive) {
                consume(CobolSyntax.GREATER_EQUAL, "Se esperaba '>' o '>=' en condición UNTIL");
            }
            String endExpr = parseExpressionUntil(STATEMENT_STARTERS);
            List body = parseStatementList(Set.of(CobolSyntax.END_PERFORM, CobolSyntax.DOT));
            if (!match(CobolSyntax.END_PERFORM)) {
                consume(CobolSyntax.DOT, "Se esperaba 'END-PERFORM' o '.'");
            } else {
                match(CobolSyntax.DOT);
            }
            report.registerBlock(
                    "ForBlock",
                    "Bucle iterativo PERFORM VARYING sobre '" + iterVar.lexeme() + "'",
                    performToken.line()
            );
            return new IterativeLoopBlock(iterVar.lexeme(), startExpr, endExpr, inclusive, body);
        }
        if (match(CobolSyntax.UNTIL)) {
            String untilCond = parseExpressionUntil(STATEMENT_STARTERS);
            List body = parseStatementList(Set.of(CobolSyntax.END_PERFORM, CobolSyntax.DOT));
            if (!match(CobolSyntax.END_PERFORM)) {
                consume(CobolSyntax.DOT, "Se esperaba 'END-PERFORM' o '.'");
            } else {
                match(CobolSyntax.DOT);
            }
            report.registerBlock(
                    "WhileBlock",
                    "Bucle condicional PERFORM UNTIL (" + untilCond + ")",
                    performToken.line()
            );
            return new ConditionalLoopBlock("NOT (" + untilCond + ")", body);
        }
        CobolToken t = peek();
        throw new SyntaxException("Variante de PERFORM no soportada (use PERFORM UNTIL o PERFORM VARYING)", t.line(), t.column());
    }
    private Set endOfStatementStops() {
        return Set.of(
                CobolSyntax.DOT, CobolSyntax.ELSE, CobolSyntax.END_IF, CobolSyntax.END_PERFORM,
                CobolSyntax.MOVE, CobolSyntax.COMPUTE, CobolSyntax.ADD, CobolSyntax.SUBTRACT,
                CobolSyntax.DISPLAY, CobolSyntax.IF, CobolSyntax.PERFORM, CobolSyntax.STOP
        );
    }
    private String parseExpressionUntil(Set stopTokens) {
        StringBuilder expr = new StringBuilder();
        int parenDepth = 0;
        while (!isAtEnd()) {
            CobolSyntax currentType = peek().type();
            if (parenDepth == 0 && stopTokens.contains(currentType)) {
                break;
            }
            CobolToken t = advance();
            if (t.type() == CobolSyntax.LPAREN) parenDepth++;
            if (t.type() == CobolSyntax.RPAREN) parenDepth--;
            String val = switch (t.type()) {
                case ZERO -> "0";
                case SPACE -> "";
                default -> t.lexeme();
            };
            expr.append(val).append(" ");
        }
        if (expr.isEmpty()) {
            CobolToken t = peek();
            throw new SyntaxException("Se esperaba una expresión válida", t.line(), t.column());
        }
        return expr.toString().trim();
    }
    private void synchronize() {
        while (!isAtEnd()) {
            if (tokens.get(current - 1).type() == CobolSyntax.DOT) return;
            if (STATEMENT_STARTERS.contains(peek().type()) || peek().type() == CobolSyntax.END_IF || peek().type() == CobolSyntax.END_PERFORM) {
                return;
            }
        advance();
        }
    }
    private CobolToken consume(CobolSyntax expected, String errorMessage) {
        if (check(expected)) return advance();
        CobolToken t = peek();
        throw new SyntaxException(errorMessage + " (se encontró '" + t.lexeme() + "')", t.line(), t.column());
    }
    private boolean match(CobolSyntax type) {
        if (check(type)) { advance(); return true; }
        return false;
    }
    private boolean check(CobolSyntax type) { return !isAtEnd() && peek().type() == type; }
    private CobolToken advance() { if (!isAtEnd()) current++; return tokens.get(current - 1); }
    private CobolToken peek() { return tokens.get(current); }
    private boolean isAtEnd() { return peek().type() == CobolSyntax.EOF; }
}

