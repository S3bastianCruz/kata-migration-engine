package org.acme.utils.token.Cobol;

public record CobolToken(CobolSyntax type, String lexeme, int line, int column) {}
