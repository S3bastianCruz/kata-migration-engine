package org.acme.utils.block;

import java.util.List;

public record ConditionalBlock(String condition, List<CodeBlock> thenBlock, List<CodeBlock> elseBlock) implements CodeBlock {
}
