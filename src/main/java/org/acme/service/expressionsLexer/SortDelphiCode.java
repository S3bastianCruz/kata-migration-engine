package org.acme.service.expressionsLexer;

import jakarta.enterprise.context.ApplicationScoped;
import org.acme.Exception.SyntaxException;
import org.acme.utils.token.Delphi.DelphiToken;
import org.acme.utils.token.Token;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.List;
import java.util.ArrayList;

@ApplicationScoped
public class SortDelphiCode {

    private static final Map<String, DelphiToken> KEYWORDS = Map.ofEntries(

            Map.entry("PROGRAM", DelphiToken.PROGRAM),
            Map.entry("CONST", DelphiToken.CONST),
            Map.entry("TYPE", DelphiToken.TYPE),
            Map.entry("VAR", DelphiToken.VAR),
            Map.entry("BEGIN", DelphiToken.BEGIN),
            Map.entry("END", DelphiToken.END),
            Map.entry("PROCEDURE", DelphiToken.PROCEDURE),
            Map.entry("FUNCTION", DelphiToken.FUNCTION),

            Map.entry("INTEGER", DelphiToken.INTEGER),
            Map.entry("REAL", DelphiToken.REAL),
            Map.entry("DOUBLE", DelphiToken.DOUBLE),
            Map.entry("STRING", DelphiToken.STRING),
            Map.entry("CHAR", DelphiToken.CHAR),
            Map.entry("BOOLEAN", DelphiToken.BOOLEAN),
            Map.entry("TRUE", DelphiToken.TRUE),
            Map.entry("FALSE", DelphiToken.FALSE),

            Map.entry("IF", DelphiToken.IF),
            Map.entry("THEN", DelphiToken.THEN),
            Map.entry("ELSE", DelphiToken.ELSE),
            Map.entry("CASE", DelphiToken.CASE),
            Map.entry("OF", DelphiToken.OF),
            Map.entry("WHILE", DelphiToken.WHILE),
            Map.entry("DO", DelphiToken.DO),
            Map.entry("FOR", DelphiToken.FOR),
            Map.entry("TO", DelphiToken.TO),
            Map.entry("DOWNTO", DelphiToken.DOWNTO),
            Map.entry("REPEAT", DelphiToken.REPEAT),
            Map.entry("UNTIL", DelphiToken.UNTIL),

            Map.entry("AND", DelphiToken.AND),
            Map.entry("OR", DelphiToken.OR),
            Map.entry("NOT", DelphiToken.NOT),
            Map.entry("DIV", DelphiToken.DIV),
            Map.entry("MOD", DelphiToken.MOD),

            Map.entry("WRITELN", DelphiToken.WRITELN),
            Map.entry("WRITE", DelphiToken.WRITE),
            Map.entry("READLN", DelphiToken.READLN)
    );


    private static final Pattern MASTER_PATTERN = Pattern.compile(
            "(?<WHITESPACE>[ \\t\\r\\n]+)|" +
                    "(?<COMMENT>\\{[^}]*\\}|\\(\\*[\\s\\S]*?\\*\\)|//[^\\r\\n]*)|" +
                    "(?<STRING>'(?:''|[^'])*')|" +
                    "(?<NUMBER>\\d+(?:\\.\\d+)?)|" +
                    "(?<MULTIOP>:=|<>|>=|<=)|" +
                    "(?<SYMBOL>[;:.,=><+\\-*/()\\[\\]])|" +
                    "(?<WORD>[a-zA-Z_][a-zA-Z0-9_]*)"
    );

    public List<Token> tokenize(String source) {
        List<Token> tokens = new ArrayList<>();
        Matcher matcher = MASTER_PATTERN.matcher(source);

        int pos = 0;
        int line = 1;
        int column = 1;
        int length = source.length();

        while (pos < length) {
            matcher.region(pos, length);

            if (!matcher.lookingAt()) {
                throw new SyntaxException("Carácter no reconocido: '" + source.charAt(pos) + "'", line, column);
            }

            String matchedText = matcher.group();
            if (matcher.group("WHITESPACE") == null && matcher.group("COMMENT") == null) {
                tokens.add(createToken(matcher, matchedText, line, column));
            }
            int[] newPos = updatePosition(matchedText, line, column);
            line = newPos[0];
            column = newPos[1];
            pos = matcher.end();
        }

        tokens.add(new Token(DelphiToken.EOF, "", line, column));
        return tokens;
    }

    private Token createToken(Matcher matcher, String text, int line, int column) {
        if (matcher.group("STRING") != null) {
            String content = text.substring(1, text.length() - 1).replace("''", "'");
            return new Token(DelphiToken.STRING_LITERAL, "\"" + content + "\"", line, column);
        }
        if (matcher.group("NUMBER") != null) {
            return new Token(DelphiToken.NUMBER_LITERAL, text, line, column);
        }
        if (matcher.group("MULTIOP") != null) {
            return switch (text) {
                case ":=" -> new Token(DelphiToken.ASSIGN, ":=", line, column);
                case "<>" -> new Token(DelphiToken.NOT_EQUALS, "!=", line, column);
                case ">=" -> new Token(DelphiToken.GREATER_EQUAL, ">=", line, column);
                case "<=" -> new Token(DelphiToken.LESS_EQUAL, "<=", line, column);
                default -> throw new SyntaxException("Operador no soportado: " + text, line, column);
            };
        }
        if (matcher.group("WORD") != null) {
            DelphiToken type = KEYWORDS.getOrDefault(text.toUpperCase(), DelphiToken.IDENTIFIER);
            return new Token(type, text, line, column);
        }
        if (matcher.group("SYMBOL") != null) {
            DelphiToken type = switch (text) {
                case ";" -> DelphiToken.SEMICOLON;
                case ":" -> DelphiToken.COLON;
                case "." -> DelphiToken.DOT;
                case "," -> DelphiToken.COMMA;
                case "=" -> DelphiToken.EQUALS;
                case ">" -> DelphiToken.GREATER;
                case "<" -> DelphiToken.LESS;
                case "+" -> DelphiToken.PLUS;
                case "-" -> DelphiToken.MINUS;
                case "*" -> DelphiToken.MULTIPLY;
                case "/" -> DelphiToken.DIVIDE;
                case "(" -> DelphiToken.LPAREN;
                case ")" -> DelphiToken.RPAREN;
                case "[" -> DelphiToken.LBRACKET;
                case "]" -> DelphiToken.RBRACKET;
                default -> throw new SyntaxException("Símbolo no soportado: " + text, line, column);
            };
            String mappedLexeme = text.equals("=") ? "==" : text;
            return new Token(type, mappedLexeme, line, column);
        }
        throw new SyntaxException("Token desconocido: " + text, line, column);
    }

    private int[] updatePosition(String text, int line, int column) {
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                line++;
                column = 1;
            } else {
                column++;
            }
        }
        return new int[]{line, column};
    }
}
