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
    private static final Map<String, DelphiToken> KEYWORDS = Map.of(
            "PROGRAM", DelphiToken.PROGRAM,
            "VAR", DelphiToken.VAR,
            "BEGIN", DelphiToken.BEGIN,
            "END", DelphiToken.END,
            "IF", DelphiToken.IF,
            "THEN", DelphiToken.THEN,
            "ELSE", DelphiToken.ELSE,
            "INTEGER", DelphiToken.INTEGER,
            "STRING", DelphiToken.STRING
    );

    private static final Pattern MASTER_PATTERN = Pattern.compile(
            "(?<WHITESPACE>[ \\t\\r\\n]+)|" +
                    "(?<COMMENT>\\{[^}]*\\}|//[^\\r\\n]*)|" +
                    "(?<STRING>'[^']*')|" +
                    "(?<NUMBER>\\d+)|" +
                    "(?<ASSIGN>:=)|" +
                    "(?<SYMBOL>[;:.,=><+()])|" +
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
            String content = text.substring(1, text.length() - 1);
            return new Token(DelphiToken.STRING_LITERAL, "\"" + content + "\"", line, column);
        }
        if (matcher.group("NUMBER") != null) {
            return new Token(DelphiToken.NUMBER_LITERAL, text, line, column);
        }
        if (matcher.group("ASSIGN") != null) {
            return new Token(DelphiToken.ASSIGN, ":=", line, column);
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
                case "=" -> DelphiToken.EQUALS;
                case ">" -> DelphiToken.GREATER;
                case "<" -> DelphiToken.LESS;
                case "+" -> DelphiToken.PLUS;
                case "(" -> DelphiToken.LPAREN;
                case ")" -> DelphiToken.RPAREN;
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
