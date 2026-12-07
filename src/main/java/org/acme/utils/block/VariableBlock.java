package org.acme.utils.block;

public record VariableBlock(String name, String dataType, String initialValue) implements CodeBlock {}
