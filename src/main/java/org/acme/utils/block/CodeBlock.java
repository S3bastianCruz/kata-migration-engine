package org.acme.utils.block;

public sealed interface CodeBlock permits ConditionalBlock, InitializeBlock, PrintBlock, ReservedBlock, VariableBlock {
}
