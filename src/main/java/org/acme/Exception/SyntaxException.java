package org.acme.Exception;

import lombok.Data;

@Data
public class SyntaxException extends RuntimeException {
    private final int line;
    private final int column;

    public SyntaxException(String message, int line, int column) {
        super(String.format("Error de sintaxis en línea %d, columna %d: %s", line, column, message));
        this.line = line;
        this.column = column;
    }
}
