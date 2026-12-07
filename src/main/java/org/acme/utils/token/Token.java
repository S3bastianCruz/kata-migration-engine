package org.acme.utils.token;

import org.acme.utils.token.Delphi.DelphiToken;

public record Token(DelphiToken type, String lexeme, int line, int column) {}

