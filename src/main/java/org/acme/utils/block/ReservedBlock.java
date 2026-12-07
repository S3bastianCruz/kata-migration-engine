package org.acme.utils.block;

import java.util.List;

public record ReservedBlock (String name, List<CodeBlock> statements) implements CodeBlock {}
