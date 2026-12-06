package goruby.token;

/** A Type represents a type of a known token. Constants are declared in Go iota order; ordinal() is the Go value. */
// go: token.Type
public enum Type {
    // go: token.ILLEGAL
    ILLEGAL,
    // go: token.EOF
    EOF,
    // go: token.literal_beg
    literal_beg,
    // go: token.IDENT
    IDENT,
    // go: token.CONST
    CONST,
    // go: token.GLOBAL
    GLOBAL,
    // go: token.INT
    INT,
    // go: token.STRING
    STRING,
    // go: token.literal_end
    literal_end,
    // go: token.operator_beg
    operator_beg,
    // go: token.operator_assign_beg
    operator_assign_beg,
    // go: token.ASSIGN
    ASSIGN,
    // go: token.ADDASSIGN
    ADDASSIGN,
    // go: token.SUBASSIGN
    SUBASSIGN,
    // go: token.MULASSIGN
    MULASSIGN,
    // go: token.DIVASSIGN
    DIVASSIGN,
    // go: token.MODASSIGN
    MODASSIGN,
    // go: token.operator_assign_end
    operator_assign_end,
    // go: token.PLUS
    PLUS,
    // go: token.MINUS
    MINUS,
    // go: token.BANG
    BANG,
    // go: token.ASTERISK
    ASTERISK,
    // go: token.SLASH
    SLASH,
    // go: token.MODULO
    MODULO,
    // go: token.AND
    AND,
    // go: token.LOGICALAND
    LOGICALAND,
    // go: token.PIPE
    PIPE,
    // go: token.LOGICALOR
    LOGICALOR,
    // go: token.LT
    LT,
    // go: token.LTE
    LTE,
    // go: token.GT
    GT,
    // go: token.GTE
    GTE,
    // go: token.EQ
    EQ,
    // go: token.NOTEQ
    NOTEQ,
    // go: token.SPACESHIP
    SPACESHIP,
    // go: token.LSHIFT
    LSHIFT,
    // go: token.operator_end
    operator_end,
    // go: token.HASHROCKET
    HASHROCKET,
    // go: token.NEWLINE
    NEWLINE,
    // go: token.COMMA
    COMMA,
    // go: token.SEMICOLON
    SEMICOLON,
    // go: token.HASH
    HASH,
    // go: token.CAPTURE
    CAPTURE,
    // go: token.DOT
    DOT,
    // go: token.COLON
    COLON,
    // go: token.LPAREN
    LPAREN,
    // go: token.RPAREN
    RPAREN,
    // go: token.LBRACE
    LBRACE,
    // go: token.RBRACE
    RBRACE,
    // go: token.LBRACKET
    LBRACKET,
    // go: token.RBRACKET
    RBRACKET,
    // go: token.SCOPE
    SCOPE,
    // go: token.AT
    AT,
    // go: token.QMARK
    QMARK,
    // go: token.SYMBEG
    SYMBEG,
    // go: token.keyword_beg
    keyword_beg,
    // go: token.DEF
    DEF,
    // go: token.SELF
    SELF,
    // go: token.END
    END,
    // go: token.IF
    IF,
    // go: token.THEN
    THEN,
    // go: token.ELSE
    ELSE,
    // go: token.UNLESS
    UNLESS,
    // go: token.TRUE
    TRUE,
    // go: token.FALSE
    FALSE,
    // go: token.RETURN
    RETURN,
    // go: token.NIL
    NIL,
    // go: token.MODULE
    MODULE,
    // go: token.CLASS
    CLASS,
    // go: token.DO
    DO,
    // go: token.YIELD
    YIELD,
    // go: token.BEGIN
    BEGIN,
    // go: token.RESCUE
    RESCUE,
    // go: token.WHILE
    WHILE,
    // go: token.KEYWORD__FILE__
    KEYWORD__FILE__,
    // go: token.keyword_end
    keyword_end;

    // go: token.Type.String
    @Override
    public String toString() {
        String s = switch (this) {
            case ILLEGAL -> "ILLEGAL";
            case EOF -> "EOF";
            case IDENT -> "IDENT";
            case CONST -> "CONST";
            case GLOBAL -> "GLOBAL";
            case INT -> "INT";
            case STRING -> "STRING";
            case ASSIGN -> "=";
            case ADDASSIGN -> "+=";
            case SUBASSIGN -> "-=";
            case MULASSIGN -> "*=";
            case DIVASSIGN -> "/=";
            case MODASSIGN -> "%=";
            case PLUS -> "+";
            case MINUS -> "-";
            case BANG -> "!";
            case ASTERISK -> "*";
            case SLASH -> "/";
            case MODULO -> "%";
            case AND -> "&";
            case CAPTURE -> "&";
            case LOGICALAND -> "&&";
            case LOGICALOR -> "||";
            case LT -> "<";
            case LTE -> "<=";
            case GT -> ">";
            case GTE -> ">=";
            case EQ -> "==";
            case NOTEQ -> "!=";
            case SPACESHIP -> "<=>";
            case LSHIFT -> "<<";
            case NEWLINE -> "NEWLINE";
            case COMMA -> ",";
            case SEMICOLON -> ";";
            case HASH -> "#";
            case DOT -> ".";
            case COLON -> ":";
            case LPAREN -> "(";
            case RPAREN -> ")";
            case LBRACE -> "{";
            case RBRACE -> "}";
            case LBRACKET -> "[";
            case RBRACKET -> "]";
            case PIPE -> "|";
            case SCOPE -> "::";
            case HASHROCKET -> "=>";
            case AT -> "@";
            case QMARK -> "?";
            case SYMBEG -> ":";
            case DEF -> "def";
            case SELF -> "self";
            case END -> "end";
            case UNLESS -> "unless";
            case IF -> "if";
            case THEN -> "then";
            case ELSE -> "else";
            case TRUE -> "true";
            case FALSE -> "false";
            case RETURN -> "return";
            case NIL -> "nil";
            case MODULE -> "module";
            case CLASS -> "class";
            case DO -> "do";
            case YIELD -> "yield";
            case BEGIN -> "begin";
            case RESCUE -> "rescue";
            case WHILE -> "while";
            case KEYWORD__FILE__ -> "__FILE__";
            default -> "";
        };
        if (s.isEmpty()) {
            s = "token(" + ordinal() + ")";
        }
        return s;
    }

    // go: token.Type.IsLiteral
    public boolean isLiteral() {
        return literal_beg.ordinal() < ordinal() && ordinal() < literal_end.ordinal();
    }

    // go: token.Type.IsOperator
    public boolean isOperator() {
        return operator_beg.ordinal() < ordinal() && ordinal() < operator_end.ordinal();
    }

    // go: token.Type.IsAssignOperator
    public boolean isAssignOperator() {
        return operator_assign_beg.ordinal() < ordinal() && ordinal() < operator_assign_end.ordinal();
    }

    // go: token.Type.IsKeyword
    public boolean isKeyword() {
        return keyword_beg.ordinal() < ordinal() && ordinal() < keyword_end.ordinal();
    }

}
