package org.acme.service.parser;

import org.acme.Exception.SyntaxException;
import org.acme.service.reportGenerator.ReportGenerator;
import org.acme.utils.token.*;
import org.acme.utils.token.Delphi.DelphiToken;
import org.acme.utils.block.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class DelphiParse {

    private final List<Token> tokens;
    private final ReportGenerator report;
    private int current = 0;

    private static final Set<DelphiToken> SUPPORTED_TYPES = Set.of(
            DelphiToken.INTEGER,
            DelphiToken.REAL,
            DelphiToken.DOUBLE,
            DelphiToken.STRING,
            DelphiToken.CHAR,
            DelphiToken.BOOLEAN
    );

    public DelphiParse(List<Token> tokens, ReportGenerator report) {
        this.tokens = tokens;
        this.report = report;
    }

    public ReservedBlock parseProgram() {
        String programName = "DelphiSnippet";
        int startLine = peek().line();

        if (match(DelphiToken.PROGRAM)) {
            Token progName = consume(DelphiToken.IDENTIFIER, "Se esperaba el nombre del programa");
            programName = progName.lexeme();
            consume(DelphiToken.SEMICOLON, "Se esperaba ';' después del nombre del programa");
            report.registerBlock("ReservedBlock", "Programa Delphi '" + programName + "' identificado", startLine);
        } else {
            report.registerBlock("ReservedBlock", "Fragmento parcial de código Delphi identificado", startLine);
        }

        List<CodeBlock> statements = new ArrayList<>();

        if (match(DelphiToken.VAR)) {
            statements.addAll(parseVarSection());
        }

        if (match(DelphiToken.BEGIN)) {
            statements.addAll(parseStatementList());
            consume(DelphiToken.END, "Se esperaba 'end' para cerrar el programa");
            consume(DelphiToken.DOT, "Se esperaba '.' final después de 'end'");
        } else {
            statements.addAll(parseStatementList());
        }

        return new ReservedBlock(programName, statements);
    }

    private List<CodeBlock> parseVarSection() {
        List<CodeBlock> declarations = new ArrayList<>();

        while (check(DelphiToken.IDENTIFIER)) {
            try {
                List<Token> varNames = new ArrayList<>();
                varNames.add(advance());

                while (match(DelphiToken.COMMA)) {
                    varNames.add(consume(DelphiToken.IDENTIFIER, "Se esperaba un nombre de variable después de ','"));
                }

                consume(DelphiToken.COLON, "Se esperaba ':' después de '" + varNames.getLast().lexeme() + "'");

                Token typeToken = advance();
                if (!SUPPORTED_TYPES.contains(typeToken.type())) {
                    throw new SyntaxException("Tipo no soportado: " + typeToken.lexeme(), typeToken.line(), typeToken.column());
                }

                consume(DelphiToken.SEMICOLON, "Se esperaba ';' al finalizar la declaración");

                for (Token varToken : varNames) {
                    declarations.add(new VariableBlock(varToken.lexeme(), typeToken.lexeme(), null));
                    report.registerBlock(
                            "VariableBlock",
                            "Variable '" + varToken.lexeme() + "' declarada de tipo " + typeToken.lexeme(),
                            varToken.line()
                    );
                }
            } catch (SyntaxException ex) {
                report.addError(ex.getMessage(), ex.getLine(), ex.getColumn());
                synchronize();
            }
        }
        return declarations;
    }

    private List<CodeBlock> parseStatementList() {
        List<CodeBlock> list = new ArrayList<>();
        while (!check(DelphiToken.END) && !isAtEnd()) {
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
        if (match(DelphiToken.IF)) {
            return parseIfStatement();
        }
        if (match(DelphiToken.WHILE)) {
            return parseWhileStatement();
        }
        if (match(DelphiToken.FOR)) {
            return parseForStatement();
        }
        if (match(DelphiToken.WRITELN) || match(DelphiToken.WRITE)) {
            return parsePrintStatement();
        }
        if (check(DelphiToken.IDENTIFIER)) {
            return parseAssignment();
        }

        Token unexpected = peek();
        throw new SyntaxException("Instrucción no reconocida: '" + unexpected.lexeme() + "'", unexpected.line(), unexpected.column());
    }

    private CodeBlock parseAssignment() {
        Token target = consume(DelphiToken.IDENTIFIER, "Se esperaba un identificador");
        consume(DelphiToken.ASSIGN, "Se esperaba ':=' en la asignación");
        String expr = parseExpressionUntil(DelphiToken.SEMICOLON);
        consume(DelphiToken.SEMICOLON, "Se esperaba ';' al final de la asignación");

        report.registerBlock("InitializeBlock", "Asignación directa a '" + target.lexeme() + "'", target.line());
        return new InitializeBlock(target.lexeme(), expr);
    }

    private CodeBlock parsePrintStatement() {
        Token printToken = tokens.get(current - 1);
        consume(DelphiToken.LPAREN, "Se esperaba '(' después de WriteLn/Write");
        String expr = parseExpressionUntil(DelphiToken.RPAREN);
        consume(DelphiToken.RPAREN, "Se esperaba ')' cerrando WriteLn/Write");
        consume(DelphiToken.SEMICOLON, "Se esperaba ';' después de WriteLn/Write");

        report.registerBlock("PrintBlock", "Salida en consola (" + printToken.lexeme() + ")", printToken.line());
        return new PrintBlock(expr);
    }

    private CodeBlock parseIfStatement() {
        Token ifToken = tokens.get(current - 1);
        String condition = parseExpressionUntil(DelphiToken.THEN);
        consume(DelphiToken.THEN, "Se esperaba 'then' después de la condición del 'if'");

        consume(DelphiToken.BEGIN, "Se esperaba 'begin' después de 'then'");
        List<CodeBlock> thenBranch = parseStatementList();
        consume(DelphiToken.END, "Se esperaba 'end' cerrando el bloque 'then'");

        List<CodeBlock> elseBranch = List.of();
        boolean hasElse = false;
        if (match(DelphiToken.ELSE)) {
            hasElse = true;
            consume(DelphiToken.BEGIN, "Se esperaba 'begin' después de 'else'");
            elseBranch = parseStatementList();
            consume(DelphiToken.END, "Se esperaba 'end' cerrando el bloque 'else'");
        }
        consume(DelphiToken.SEMICOLON, "Se esperaba ';' después de la estructura 'if'");

        report.registerBlock(
                "ConditionalBlock",
                hasElse ? "Estructura condicional IF-THEN-ELSE" : "Estructura condicional simple IF-THEN",
                ifToken.line()
        );
        return new ConditionalBlock(condition, thenBranch, elseBranch);
    }

    private CodeBlock parseWhileStatement() {
        Token whileToken = tokens.get(current - 1);
        String condition = parseExpressionUntil(DelphiToken.DO);
        consume(DelphiToken.DO, "Se esperaba 'do' después de la condición del 'while'");

        consume(DelphiToken.BEGIN, "Se esperaba 'begin' después de 'do'");
        List<CodeBlock> body = parseStatementList();
        consume(DelphiToken.END, "Se esperaba 'end' cerrando el bloque 'while'");
        consume(DelphiToken.SEMICOLON, "Se esperaba ';' después de la estructura 'while'");

        report.registerBlock("WhileBlock", "Bucle condicional WHILE (" + condition + ")", whileToken.line());
        return new ConditionalLoopBlock(condition, body);
    }

    private CodeBlock parseForStatement() {
        Token forToken = tokens.get(current - 1);
        Token iterVar = consume(DelphiToken.IDENTIFIER, "Se esperaba una variable de control después de 'for'");
        consume(DelphiToken.ASSIGN, "Se esperaba ':=' en el ciclo 'for'");

        String startExpr = parseExpressionUntil(DelphiToken.TO, DelphiToken.DOWNTO);
        boolean isAscending = match(DelphiToken.TO);
        if (!isAscending) {
            consume(DelphiToken.DOWNTO, "Se esperaba 'to' o 'downto' en el ciclo 'for'");
        }

        String endExpr = parseExpressionUntil(DelphiToken.DO);
        consume(DelphiToken.DO, "Se esperaba 'do' en el ciclo 'for'");

        consume(DelphiToken.BEGIN, "Se esperaba 'begin' después de 'do'");
        List<CodeBlock> body = parseStatementList();
        consume(DelphiToken.END, "Se esperaba 'end' cerrando el bloque 'for'");
        consume(DelphiToken.SEMICOLON, "Se esperaba ';' después de la estructura 'for'");

        report.registerBlock(
                "ForBlock",
                "Bucle iterativo FOR sobre '" + iterVar.lexeme() + "' (" + startExpr + ".." + endExpr + ")",
                forToken.line()
        );
        return new IterativeLoopBlock(iterVar.lexeme(), startExpr, endExpr, true, body);
    }

    private String parseExpressionUntil(DelphiToken... stopTokens) {
        Set<DelphiToken> stops = Set.of(stopTokens);
        StringBuilder expr = new StringBuilder();
        int parenDepth = 0;

        while (!isAtEnd()) {
            DelphiToken currentType = peek().type();
            if (parenDepth == 0 && stops.contains(currentType)) {
                break;
            }

            Token t = advance();
            if (t.type() == DelphiToken.LPAREN) {
                parenDepth++;
                expr.append("(");
            } else if (t.type() == DelphiToken.RPAREN) {
                parenDepth--;
                if (parenDepth < 0) {
                    current--;
                    break;
                }
                expr.append(") ");
            } else {
                String val = switch (t.type()) {
                    case IDENTIFIER -> t.lexeme().toLowerCase();
                    case MOD -> "%";
                    case DIV -> "/";
                    default -> t.lexeme();
                };
                expr.append(val).append(" ");
            }
        }
        if (expr.isEmpty()) {
            Token t = peek();
            throw new SyntaxException("Se esperaba una expresión válida", t.line(), t.column());
        }
        return expr.toString().trim();
    }
    private void synchronize() {
        while (!isAtEnd()) {
            if (tokens.get(current - 1).type() == DelphiToken.SEMICOLON) return;
            if (Set.of(DelphiToken.IF, DelphiToken.WHILE, DelphiToken.FOR, DelphiToken.VAR, DelphiToken.END).contains(peek().type())) {
                return;
            }
            advance();
        }
    }
    private Token consume(DelphiToken expected, String errorMessage) {
        if (check(expected)) return advance();
        Token t = peek();
        throw new SyntaxException(errorMessage + " (se encontró '" + t.lexeme() + "')", t.line(), t.column());
    }
    private boolean match(DelphiToken type) {
        if (check(type)) { advance(); return true; }
        return false;
    }
    private boolean check(DelphiToken type) { return !isAtEnd() && peek().type() == type; }
    private Token advance() { if (!isAtEnd()) current++; return tokens.get(current - 1); }
    private Token peek() { return tokens.get(current); }
    private boolean isAtEnd() { return peek().type() == DelphiToken.EOF; }
}

