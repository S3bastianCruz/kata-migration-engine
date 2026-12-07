package org.acme.service.builder.python;

public class CodeBuilder {
    private final String indentUnit;
    private final String commentPrefix;
    private final StringBuilder buffer = new StringBuilder();
    private int indentLevel = 0;

    public CodeBuilder(String indentUnit, String commentPrefix) {
        this.indentUnit = indentUnit;
        this.commentPrefix = commentPrefix;
    }

    public static CodeBuilder forPython() {
        return new CodeBuilder("    ", "# ");
    }

    public static CodeBuilder forCStyle() { // Java, C#, TypeScript, Go
        return new CodeBuilder("    ", "// ");
    }

    public CodeBuilder indent() { indentLevel++; return this; }
    public CodeBuilder dedent() { if (indentLevel > 0) indentLevel--; return this; }

    public CodeBuilder appendLine(String line) {
        if (line == null || line.isBlank()) {
            buffer.append("\n");
            return this;
        }
        buffer.append(indentUnit.repeat(indentLevel)).append(line).append("\n");
        return this;
    }

    public CodeBuilder appendComment(String comment) {
        return appendLine(commentPrefix + comment);
    }

    public CodeBuilder appendBlankLine() {
        buffer.append("\n");
        return this;
    }

    public CodeBuilder block(Runnable blockActions) {
        indent();
        try {
            blockActions.run();
        } finally {
            dedent();
        }
        return this;
    }

    public String build() {
        return buffer.toString();
    }
}
