package org.acme.utils.block;

import java.util.List;

public record IterativeLoopBlock(String iterator, String start, String end, Boolean inclusive, List<CodeBlock> structure) implements CodeBlock {
}
