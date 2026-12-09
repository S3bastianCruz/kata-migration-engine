package org.acme.utils.block;

import java.util.List;

public record ConditionalLoopBlock( String condition, List<CodeBlock> structure) implements CodeBlock {
}
