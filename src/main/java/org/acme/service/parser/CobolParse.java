package org.acme.service.parser;

import org.acme.Exception.SyntaxException;
import org.acme.utils.token.Cobol.*;
import org.acme.utils.block.*;

import java.util.ArrayList;
import java.util.List;

public class CobolParse {

    private final List<CobolToken> tokens;
    private int current = 0;

    public CobolParse(List<CobolToken> tokens) {
        this.tokens = tokens;
    }

    public ReservedBlock parseProgram() {
        String programName = parseIdentificationDivision();
        List<CodeBlock> statements = new ArrayList<>();

        if (match(CobolSyntax.DATA)) {
            statements.addAll(parseDataDivision());
        }

        consume(CobolSyntax.PROCEDURE, "Se esperaba 'PROCEDURE DIVISION'");
        consume(CobolSyntax.DIVISION, "Se esperaba 'DIVISION' después de 'PROCEDURE'");
        consume(CobolSyntax.DOT, "Se esperaba '.' después de 'PROCEDURE DIVISION'");

        statements.addAll(parseProcedureStatements());
        return new ReservedBlock(programName, statements);
    }

    private String parseIdentificationDivision() {
        consume(CobolSyntax.IDENTIFICATION, "El programa COBOL debe iniciar con 'IDENTIFICATION DIVISION'");
        consume(CobolSyntax.DIVISION, "Se esperaba 'DIVISION'");
        consume(CobolSyntax.DOT, "Se esperaba '.'");

        consume(CobolSyntax.PROGRAM_ID, "Se esperaba 'PROGRAM-ID'");
        consume(CobolSyntax.DOT, "Se esperaba '.' después de 'PROGRAM-ID'");
        CobolToken progId = consume(CobolSyntax.IDENTIFIER, "Se esperaba el nombre del programa");
        consume(CobolSyntax.DOT, "Se esperaba '.' después del nombre del programa");

        return progId.lexeme();
    }

    private List<CodeBlock> parseDataDivision() {
        consume(CobolSyntax.DIVISION, "Se esperaba 'DIVISION' después de 'DATA'");
        consume(CobolSyntax.DOT, "Se esperaba '.'");

        List<CodeBlock> vars = new ArrayList<>();
        if (match(CobolSyntax.WORKING_STORAGE)) {
            consume(CobolSyntax.SECTION, "Se esperaba 'SECTION'");
            consume(CobolSyntax.DOT, "Se esperaba '.'");

            while (check(CobolSyntax.NUMBER_LITERAL)) {
                advance();
                CobolToken varName = consume(CobolSyntax.IDENTIFIER, "Se esperaba nombre de variable");
                consume(CobolSyntax.PIC, "Se esperaba cláusula 'PIC'");

                String picType = parsePicClause();
                String initialValue = null;

                if (match(CobolSyntax.VALUE)) {
                    CobolToken valToken = advance();
                    initialValue = valToken.lexeme();
                }

                consume(CobolSyntax.DOT, "Se esperaba '.' al finalizar la declaración de " + varName.lexeme());
                vars.add(new VariableBlock(varName.lexeme(), picType, initialValue));
            }
        }
        return vars;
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

    private List<CodeBlock> parseProcedureStatements() {
        List<CodeBlock> list = new ArrayList<>();
        while (!isAtEnd() && !check(CobolSyntax.ELSE) && !check(CobolSyntax.END_IF)) {
            if (match(CobolSyntax.MOVE)) {
                list.add(parseMoveStatement());
            } else if (match(CobolSyntax.DISPLAY)) {
                list.add(parseDisplayStatement());
            } else if (match(CobolSyntax.IF)) {
                list.add(parseIfStatement());
            } else if (match(CobolSyntax.STOP)) {
                consume(CobolSyntax.RUN, "Se esperaba 'RUN' después de 'STOP'");
                match(CobolSyntax.DOT);
                break;
            } else if (match(CobolSyntax.DOT)) {
                // Punto separador opcional entre sentencias
            } else {
                CobolToken unexpected = peek();
                throw new SyntaxException("Instrucción COBOL no soportada: '" + unexpected.lexeme() + "'", unexpected.line(), unexpected.column());
            }
        }
        return list;
    }

    private CodeBlock parseMoveStatement() {
        CobolToken sourceVal = advance();
        consume(CobolSyntax.TO, "Se esperaba 'TO' en la instrucción MOVE");
        CobolToken targetVar = consume(CobolSyntax.IDENTIFIER, "Se esperaba variable destino después de 'TO'");
        match(CobolSyntax.DOT); // El punto es opcional si está dentro de un IF
        return new InitializeBlock(targetVar.lexeme(), sourceVal.lexeme());
    }

    private CodeBlock parseDisplayStatement() {
        List<String> items = new ArrayList<>();
        while (!check(CobolSyntax.DOT) && !check(CobolSyntax.ELSE) &&
                !check(CobolSyntax.END_IF) && !isStatementKeyword(peek().type()) && !isAtEnd()) {
            items.add(advance().lexeme());
        }
        match(CobolSyntax.DOT);
        return new PrintBlock(String.join(", ", items));
    }

    private CodeBlock parseIfStatement() {
        StringBuilder condition = new StringBuilder();
        while (!check(CobolSyntax.THEN) && !isStatementKeyword(peek().type()) && !isAtEnd()) {
            condition.append(advance().lexeme()).append(" ");
        }
        match(CobolSyntax.THEN);

        List<CodeBlock> thenBranch = parseProcedureStatements();
        List<CodeBlock> elseBranch = List.of();

        if (match(CobolSyntax.ELSE)) {
            elseBranch = parseProcedureStatements();
        }

        consume(CobolSyntax.END_IF, "Se esperaba 'END-IF' para cerrar el bloque IF");
        match(CobolSyntax.DOT);

        return new ConditionalBlock(condition.toString().trim(), thenBranch, elseBranch);
    }

    private boolean isStatementKeyword(CobolSyntax type) {
        return type == CobolSyntax.MOVE || type == CobolSyntax.DISPLAY ||
                type == CobolSyntax.IF || type == CobolSyntax.STOP;
    }

    private CobolToken consume(CobolSyntax expected, String msg) {
        if (check(expected)) return advance();
        CobolToken t = peek();
        throw new SyntaxException(msg + " (se encontró '" + t.lexeme() + "')", t.line(), t.column());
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

