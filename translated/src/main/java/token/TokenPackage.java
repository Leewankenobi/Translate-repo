package token;

/** Package-level declarations of Go package token. */
public final class TokenPackage {
    private TokenPackage() {}

    // go: token.ILLEGAL
    public static final int ILLEGAL = 0;
    // go: token.EOF
    public static final int EOF = ILLEGAL + 1;
    // go: token.literal_beg
    static final int LITERAL_BEG = EOF + 1;
    // go: token.IDENT
    public static final int IDENT = LITERAL_BEG + 1;
    // go: token.CONST
    public static final int CONST = IDENT + 1;
    // go: token.GLOBAL
    public static final int GLOBAL = CONST + 1;
    // go: token.INT
    public static final int INT = GLOBAL + 1;
    // go: token.STRING
    public static final int STRING = INT + 1;
    // go: token.literal_end
    static final int LITERAL_END = STRING + 1;
    // go: token.operator_beg
    static final int OPERATOR_BEG = LITERAL_END + 1;
    // go: token.operator_assign_beg
    static final int OPERATOR_ASSIGN_BEG = OPERATOR_BEG + 1;
    // go: token.ASSIGN
    public static final int ASSIGN = OPERATOR_ASSIGN_BEG + 1;
    // go: token.ADDASSIGN
    public static final int ADDASSIGN = ASSIGN + 1;
    // go: token.SUBASSIGN
    public static final int SUBASSIGN = ADDASSIGN + 1;
    // go: token.MULASSIGN
    public static final int MULASSIGN = SUBASSIGN + 1;
    // go: token.DIVASSIGN
    public static final int DIVASSIGN = MULASSIGN + 1;
    // go: token.MODASSIGN
    public static final int MODASSIGN = DIVASSIGN + 1;
    // go: token.operator_assign_end
    static final int OPERATOR_ASSIGN_END = MODASSIGN + 1;
    // go: token.PLUS
    public static final int PLUS = OPERATOR_ASSIGN_END + 1;
    // go: token.MINUS
    public static final int MINUS = PLUS + 1;
    // go: token.BANG
    public static final int BANG = MINUS + 1;
    // go: token.ASTERISK
    public static final int ASTERISK = BANG + 1;
    // go: token.SLASH
    public static final int SLASH = ASTERISK + 1;
    // go: token.MODULO
    public static final int MODULO = SLASH + 1;
    // go: token.AND
    public static final int AND = MODULO + 1;
    // go: token.LOGICALAND
    public static final int LOGICALAND = AND + 1;
    // go: token.PIPE
    public static final int PIPE = LOGICALAND + 1;
    // go: token.LOGICALOR
    public static final int LOGICALOR = PIPE + 1;
    // go: token.LT
    public static final int LT = LOGICALOR + 1;
    // go: token.LTE
    public static final int LTE = LT + 1;
    // go: token.GT
    public static final int GT = LTE + 1;
    // go: token.GTE
    public static final int GTE = GT + 1;
    // go: token.EQ
    public static final int EQ = GTE + 1;
    // go: token.NOTEQ
    public static final int NOTEQ = EQ + 1;
    // go: token.SPACESHIP
    public static final int SPACESHIP = NOTEQ + 1;
    // go: token.LSHIFT
    public static final int LSHIFT = SPACESHIP + 1;
    // go: token.operator_end
    static final int OPERATOR_END = LSHIFT + 1;
    // go: token.HASHROCKET
    public static final int HASHROCKET = OPERATOR_END + 1;
    // go: token.NEWLINE
    public static final int NEWLINE = HASHROCKET + 1;
    // go: token.COMMA
    public static final int COMMA = NEWLINE + 1;
    // go: token.SEMICOLON
    public static final int SEMICOLON = COMMA + 1;
    // go: token.HASH
    public static final int HASH = SEMICOLON + 1;
    // go: token.CAPTURE
    public static final int CAPTURE = HASH + 1;
    // go: token.DOT
    public static final int DOT = CAPTURE + 1;
    // go: token.COLON
    public static final int COLON = DOT + 1;
    // go: token.LPAREN
    public static final int LPAREN = COLON + 1;
    // go: token.RPAREN
    public static final int RPAREN = LPAREN + 1;
    // go: token.LBRACE
    public static final int LBRACE = RPAREN + 1;
    // go: token.RBRACE
    public static final int RBRACE = LBRACE + 1;
    // go: token.LBRACKET
    public static final int LBRACKET = RBRACE + 1;
    // go: token.RBRACKET
    public static final int RBRACKET = LBRACKET + 1;
    // go: token.SCOPE
    public static final int SCOPE = RBRACKET + 1;
    // go: token.AT
    public static final int AT = SCOPE + 1;
    // go: token.QMARK
    public static final int QMARK = AT + 1;
    // go: token.SYMBEG
    public static final int SYMBEG = QMARK + 1;
    // go: token.keyword_beg
    static final int KEYWORD_BEG = SYMBEG + 1;
    // go: token.DEF
    public static final int DEF = KEYWORD_BEG + 1;
    // go: token.SELF
    public static final int SELF = DEF + 1;
    // go: token.END
    public static final int END = SELF + 1;
    // go: token.IF
    public static final int IF = END + 1;
    // go: token.THEN
    public static final int THEN = IF + 1;
    // go: token.ELSE
    public static final int ELSE = THEN + 1;
    // go: token.UNLESS
    public static final int UNLESS = ELSE + 1;
    // go: token.TRUE
    public static final int TRUE = UNLESS + 1;
    // go: token.FALSE
    public static final int FALSE = TRUE + 1;
    // go: token.RETURN
    public static final int RETURN = FALSE + 1;
    // go: token.NIL
    public static final int NIL = RETURN + 1;
    // go: token.MODULE
    public static final int MODULE = NIL + 1;
    // go: token.CLASS
    public static final int CLASS = MODULE + 1;
    // go: token.DO
    public static final int DO = CLASS + 1;
    // go: token.YIELD
    public static final int YIELD = DO + 1;
    // go: token.BEGIN
    public static final int BEGIN = YIELD + 1;
    // go: token.RESCUE
    public static final int RESCUE = BEGIN + 1;
    // go: token.WHILE
    public static final int WHILE = RESCUE + 1;
    // go: token.KEYWORD__FILE__
    public static final int KEYWORD__FILE__ = WHILE + 1;
    // go: token.keyword_end
    static final int KEYWORD_END = KEYWORD__FILE__ + 1;

    // go: token.tokens
    static String[] tokens = buildTokens();

    private static String[] buildTokens() {
        String[] t = new String[KEYWORD__FILE__ + 1];
        java.util.Arrays.fill(t, "");
        t[ILLEGAL] = "ILLEGAL";
        t[EOF] = "EOF";
        t[IDENT] = "IDENT";
        t[CONST] = "CONST";
        t[GLOBAL] = "GLOBAL";
        t[INT] = "INT";
        t[STRING] = "STRING";
        t[ASSIGN] = "=";
        t[ADDASSIGN] = "+=";
        t[SUBASSIGN] = "-=";
        t[MULASSIGN] = "*=";
        t[DIVASSIGN] = "/=";
        t[MODASSIGN] = "%=";
        t[PLUS] = "+";
        t[MINUS] = "-";
        t[BANG] = "!";
        t[ASTERISK] = "*";
        t[SLASH] = "/";
        t[MODULO] = "%";
        t[AND] = "&";
        t[CAPTURE] = "&";
        t[LOGICALAND] = "&&";
        t[LOGICALOR] = "||";
        t[LT] = "<";
        t[LTE] = "<=";
        t[GT] = ">";
        t[GTE] = ">=";
        t[EQ] = "==";
        t[NOTEQ] = "!=";
        t[SPACESHIP] = "<=>";
        t[LSHIFT] = "<<";
        t[NEWLINE] = "NEWLINE";
        t[COMMA] = ",";
        t[SEMICOLON] = ";";
        t[HASH] = "#";
        t[DOT] = ".";
        t[COLON] = ":";
        t[LPAREN] = "(";
        t[RPAREN] = ")";
        t[LBRACE] = "{";
        t[RBRACE] = "}";
        t[LBRACKET] = "[";
        t[RBRACKET] = "]";
        t[PIPE] = "|";
        t[SCOPE] = "::";
        t[HASHROCKET] = "=>";
        t[AT] = "@";
        t[QMARK] = "?";
        t[SYMBEG] = ":";
        t[DEF] = "def";
        t[SELF] = "self";
        t[END] = "end";
        t[UNLESS] = "unless";
        t[IF] = "if";
        t[THEN] = "then";
        t[ELSE] = "else";
        t[TRUE] = "true";
        t[FALSE] = "false";
        t[RETURN] = "return";
        t[NIL] = "nil";
        t[MODULE] = "module";
        t[CLASS] = "class";
        t[DO] = "do";
        t[YIELD] = "yield";
        t[BEGIN] = "begin";
        t[RESCUE] = "rescue";
        t[WHILE] = "while";
        t[KEYWORD__FILE__] = "__FILE__";
        return t;
    }

    // go: token.keywords
    static java.util.Map<String, Integer> keywords;

    // go: token.init
    static {
        init();
    }

    private static void init() {
        keywords = new java.util.HashMap<>();
        for (int i = KEYWORD_BEG + 1; i < KEYWORD_END; i++) {
            keywords.put(tokens[i], i);
        }
    }

    // go: token.LookupIdent
    public static int lookupIdent(String ident) {
        Integer tok = keywords.get(ident);
        if (tok != null) {
            return tok;
        }
        if (Character.isUpperCase(ident.codePointAt(0))) {
            return CONST;
        }
        return IDENT;
    }

    // go: token.NewToken
    public static Token newToken(int typ, String literal, int pos) {
        return new Token(typ, literal, pos);
    }
}
