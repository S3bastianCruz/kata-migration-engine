package org.acme.service.parser;

import org.acme.Exception.SyntaxException;
import org.acme.utils.token.*;
import org.acme.utils.token.Delphi.DelphiToken;
import org.acme.utils.block.*;

import java.util.ArrayList;
import java.util.List;

public class DelphiParse {

    private final List<Token> tokens;
    private int current = 0;
    private ArrayList<String> errors;

    public DelphiParse(List<Token> tokens) {
        this.tokens = tokens;
    }

    public ReservedBlock parseProgram() {
        consume(DelphiToken.PROGRAM, "Se esperaba la palabra clave 'program' al inicio");
        Token progName = consume(DelphiToken.IDENTIFIER, "Se esperaba el nombre del programa");
        consume(DelphiToken.SEMICOLON, "Se esperaba ';' después del nombre del programa");

        List<CodeBlock> statements = new ArrayList<>();

        if (match(DelphiToken.VAR)) {
            statements.addAll(parseVarSection());
        }

        consume(DelphiToken.BEGIN, "Se esperaba 'begin' para iniciar el bloque principal");
        statements.addAll(parseStatementList());
        consume(DelphiToken.END, "Se esperaba 'end' para cerrar el programa");
        consume(DelphiToken.DOT, "Se esperaba '.' final después de 'end'");

        return new ReservedBlock(progName.lexeme(), statements);
    }

    private List<CodeBlock> parseVarSection() {
        List<CodeBlock> declarations = new ArrayList<>();
        while (check(DelphiToken.IDENTIFIER)) {
            Token varName = advance();
            consume(DelphiToken.COLON, "Se esperaba ':' después de '" + varName.lexeme() + "'");

            Token typeToken = advance();
            if (typeToken.type() != DelphiToken.INTEGER && typeToken.type() != DelphiToken.STRING) {
                throw new SyntaxException("Tipo no soportado: " + typeToken.lexeme(), typeToken.line(), typeToken.column());
            }
            consume(DelphiToken.SEMICOLON, "Se esperaba ';' al finalizar la declaración");
            declarations.add(new VariableBlock(varName.lexeme(), typeToken.lexeme(), null));
        }
        return declarations;
    }

    private List<CodeBlock> parseStatementList() {
        List<CodeBlock> list = new ArrayList<>();
        while (!check(DelphiToken.END) && !isAtEnd()) {
            list.add(parseStatement());
        }
        return list;
    }

    private CodeBlock parseStatement() {
        if (match(DelphiToken.IF)) {
            return parseIfStatement();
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
        String expr = parseExpression();
        consume(DelphiToken.SEMICOLON, "Se esperaba ';' al final de la asignación");
        return new InitializeBlock(target.lexeme(), expr);
    }

    private CodeBlock parseIfStatement() {
        String condition = parseExpression();
        consume(DelphiToken.THEN, "Se esperaba 'then' después de la condición del 'if'");

        consume(DelphiToken.BEGIN, "Se esperaba 'begin' después de 'then'");
        List<CodeBlock> thenBranch = parseStatementList();
        consume(DelphiToken.END, "Se esperaba 'end' cerrando el bloque 'then'");

        List<CodeBlock> elseBranch = List.of();
        if (match(DelphiToken.ELSE)) {
            consume(DelphiToken.BEGIN, "Se esperaba 'begin' después de 'else'");
            elseBranch = parseStatementList();
            consume(DelphiToken.END, "Se esperaba 'end' cerrando el bloque 'else'");
        }
        consume(DelphiToken.SEMICOLON, "Se esperaba ';' después de la estructura 'if'");
        return new ConditionalBlock(condition, thenBranch, elseBranch);
    }

    private String parseExpression() {
        StringBuilder expr = new StringBuilder();
        while (!check(DelphiToken.THEN) && !check(DelphiToken.SEMICOLON) && !isAtEnd()) {
            Token t = advance();
            String val = (t.type() == DelphiToken.IDENTIFIER) ? t.lexeme().toLowerCase() : t.lexeme();
            expr.append(val).append(" ");
        }
        if (expr.isEmpty()) {
            Token t = peek();
            throw new SyntaxException("Se esperaba una expresión válida", t.line(), t.column());
        }
        return expr.toString().trim();
    }

    private Token consume(DelphiToken expected, String errorMessage) {
        if (check(expected)) return advance();
        Token t = peek();
        throw new SyntaxException(errorMessage + " (se encontró '" + t.lexeme() + "')", t.line(), t.column());
    }

    private boolean match(DelphiToken type) {
        if (check(type)) {
            advance();
            return true;
        }
        return false;
    }

    private boolean check(DelphiToken type) {
        return !isAtEnd() && peek().type() == type;
    }

    private Token advance() {
        if (!isAtEnd()) current++;
        return tokens.get(current - 1);
    }

    private Token peek() { return tokens.get(current); }
    private boolean isAtEnd() { return peek().type() == DelphiToken.EOF; }
}
