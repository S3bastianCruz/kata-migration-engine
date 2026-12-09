package org.acme.service.expressionsLexer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import org.acme.Exception.SyntaxException;
import org.acme.utils.token.Cobol.*;

@ApplicationScoped
public class SortCobolCode {

    private static final Map<String, CobolSyntax> KEYWORDS = Map.ofEntries(

            Map.entry("IDENTIFICATION", CobolSyntax.IDENTIFICATION),
            Map.entry("ENVIRONMENT", CobolSyntax.ENVIRONMENT),
            Map.entry("DATA", CobolSyntax.DATA),
            Map.entry("PROCEDURE", CobolSyntax.PROCEDURE),
            Map.entry("DIVISION", CobolSyntax.DIVISION),
            Map.entry("SECTION", CobolSyntax.SECTION),
            Map.entry("PROGRAM-ID", CobolSyntax.PROGRAM_ID),
            Map.entry("WORKING-STORAGE", CobolSyntax.WORKING_STORAGE),

            Map.entry("PIC", CobolSyntax.PIC),
            Map.entry("PICTURE", CobolSyntax.PIC),
            Map.entry("VALUE", CobolSyntax.VALUE),
            Map.entry("VALUES", CobolSyntax.VALUE),

            Map.entry("ZERO", CobolSyntax.ZERO),
            Map.entry("ZEROS", CobolSyntax.ZERO),
            Map.entry("ZEROES", CobolSyntax.ZERO),
            Map.entry("SPACE", CobolSyntax.SPACE),
            Map.entry("SPACES", CobolSyntax.SPACE),
            Map.entry("TRUE", CobolSyntax.TRUE),
            Map.entry("FALSE", CobolSyntax.FALSE),

            Map.entry("MOVE", CobolSyntax.MOVE),
            Map.entry("TO", CobolSyntax.TO),
            Map.entry("COMPUTE", CobolSyntax.COMPUTE),
            Map.entry("ADD", CobolSyntax.ADD),
            Map.entry("SUBTRACT", CobolSyntax.SUBTRACT),
            Map.entry("MULTIPLY", CobolSyntax.MULTIPLY),
            Map.entry("DIVIDE", CobolSyntax.DIVIDE),
            Map.entry("FROM", CobolSyntax.FROM),
            Map.entry("BY", CobolSyntax.BY),
            Map.entry("INTO", CobolSyntax.INTO),
            Map.entry("GIVING", CobolSyntax.GIVING),

            Map.entry("DISPLAY", CobolSyntax.DISPLAY),
            Map.entry("ACCEPT", CobolSyntax.ACCEPT),

            Map.entry("IF", CobolSyntax.IF),
            Map.entry("THEN", CobolSyntax.THEN),
            Map.entry("ELSE", CobolSyntax.ELSE),
            Map.entry("END-IF", CobolSyntax.END_IF),
            Map.entry("AND", CobolSyntax.AND),
            Map.entry("OR", CobolSyntax.OR),
            Map.entry("NOT", CobolSyntax.NOT),

            Map.entry("PERFORM", CobolSyntax.PERFORM),
            Map.entry("UNTIL", CobolSyntax.UNTIL),
            Map.entry("VARYING", CobolSyntax.VARYING),
            Map.entry("TIMES", CobolSyntax.TIMES),
            Map.entry("END-PERFORM", CobolSyntax.END_PERFORM),

            Map.entry("STOP", CobolSyntax.STOP),
            Map.entry("RUN", CobolSyntax.RUN),
            Map.entry("EXIT", CobolSyntax.EXIT)
    );

    private static final Pattern MASTER_PATTERN = Pattern.compile(
            "(?<WHITESPACE>[ \\t\\r\\n]+)|" +
                    "(?<COMMENT>\\*>[^\\r\\n]*)|" +
                    "(?<STRING>'[^']*'|\"[^\"]*\")|" +
                    "(?<NUMBER>\\d+(?:\\.\\d+)?)|" +
                    "(?<MULTIOP>>=|<=|<>)|" +
                    "(?<SYMBOL>[.=><+\\-*/()])|" +
                    "(?<WORD>[a-zA-Z0-9]+(?:-[a-zA-Z0-9]+)*)"
    );

    public List<CobolToken> tokenize(String rawSource) {
        String cleanedSource = preprocessFixedFormat(rawSource);
        List<CobolToken> tokens = new ArrayList<>();
        Matcher matcher = MASTER_PATTERN.matcher(cleanedSource);

        int pos = 0;
        int line = 1;
        int column = 1;
        int length = cleanedSource.length();

        while (pos < length) {
            matcher.region(pos, length);
            if (!matcher.lookingAt()) {
                throw new SyntaxException("Carácter inválido en COBOL: '" + cleanedSource.charAt(pos) + "'", line, column);
            }

            String matched = matcher.group();

            if (matcher.group("WHITESPACE") == null && matcher.group("COMMENT") == null) {
                tokens.add(buildToken(matcher, matched, line, column));
            }

            int[] nextPos = updatePosition(matched, line, column);
            line = nextPos[0];
            column = nextPos[1];
            pos = matcher.end();
        }

        tokens.add(new CobolToken(CobolSyntax.EOF, "", line, column));
        return tokens;
    }

    private String preprocessFixedFormat(String source) {
        boolean looksFixed = source.lines().limit(15).anyMatch(l ->
                (l.length() >= 7 && (l.charAt(6) == '*' || l.charAt(6) == '/')) ||
                        (l.length() >= 6 && l.substring(0, 6).matches("\\d{6}| {6}"))
        );

        if (!looksFixed) return source;

        return source.lines().map(line -> {
            if (line.length() >= 7 && (line.charAt(6) == '*' || line.charAt(6) == '/')) {
                return " ".repeat(line.length());
            }
            int limit = Math.min(line.length(), 72);
            if (limit <= 7) return " ".repeat(line.length());

            return "       " + line.substring(7, limit);
        }).collect(Collectors.joining("\n"));
    }

    private CobolToken buildToken(Matcher matcher, String text, int line, int column) {
        if (matcher.group("STRING") != null) {
            String inner = text.substring(1, text.length() - 1);
            return new CobolToken(CobolSyntax.STRING_LITERAL, "\"" + inner + "\"", line, column);
        }
        if (matcher.group("NUMBER") != null) {
            return new CobolToken(CobolSyntax.NUMBER_LITERAL, text, line, column);
        }
        if (matcher.group("MULTIOP") != null) {
            return switch (text) {
                case ">=" -> new CobolToken(CobolSyntax.GREATER_EQUAL, ">=", line, column);
                case "<=" -> new CobolToken(CobolSyntax.LESS_EQUAL, "<=", line, column);
                case "<>" -> new CobolToken(CobolSyntax.NOT_EQUALS, "!=", line, column);
                default -> throw new SyntaxException("Operador no soportado: " + text, line, column);
            };
        }
        if (matcher.group("WORD") != null) {
            String upper = text.toUpperCase();
            CobolSyntax type = KEYWORDS.getOrDefault(upper, CobolSyntax.IDENTIFIER);
            return new CobolToken(type, upper, line, column);
        }
        if (matcher.group("SYMBOL") != null) {
            CobolSyntax type = switch (text) {
                case "." -> CobolSyntax.DOT;
                case "=" -> CobolSyntax.EQUALS;
                case ">" -> CobolSyntax.GREATER;
                case "<" -> CobolSyntax.LESS;
                case "+" -> CobolSyntax.PLUS;
                case "-" -> CobolSyntax.MINUS;
                case "*" -> CobolSyntax.MULTIPLY_OP;
                case "/" -> CobolSyntax.DIVIDE_OP;
                case "(" -> CobolSyntax.LPAREN;
                case ")" -> CobolSyntax.RPAREN;
                default -> throw new SyntaxException("Símbolo no soportado: " + text, line, column);
            };
            String mapped = text.equals("=") ? "==" : text;
            return new CobolToken(type, mapped, line, column);
        }
        throw new SyntaxException("Token no reconocido: " + text, line, column);
    }

    private int[] updatePosition(String text, int line, int column) {
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') { line++; column = 1; }
            else { column++; }
        }
        return new int[]{line, column};
    }
}
