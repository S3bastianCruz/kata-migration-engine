package org.acme.utils.block;

public sealed interface CodeBlock permits ConditionalBlock, ConditionalLoopBlock, InitializeBlock, IterativeLoopBlock, PrintBlock, ReservedBlock, VariableBlock {
}
