package goruby.token;

import java.util.Map;

/** Package-level functions and variables of Go package token. */
public final class Tokens {
    private Tokens() {}

    // go: token.tokens
    static final String[] tokens = tokensInit();

    private static String[] tokensInit() {
        // Go array literal: length is the highest index + 1; unlisted entries are "".
        String[] t = new String[Type.KEYWORD__FILE__.ordinal() + 1];
        java.util.Arrays.fill(t, "");
        t[Type.ILLEGAL.ordinal()] = "ILLEGAL";
        t[Type.EOF.ordinal()] = "EOF";

        t[Type.IDENT.ordinal()] = "IDENT";
        t[Type.CONST.ordinal()] = "CONST";
        t[Type.GLOBAL.ordinal()] = "GLOBAL";
        t[Type.INT.ordinal()] = "INT";
        t[Type.STRING.ordinal()] = "STRING";

        t[Type.ASSIGN.ordinal()] = "=";
        t[Type.ADDASSIGN.ordinal()] = "+=";
        t[Type.SUBASSIGN.ordinal()] = "-=";
        t[Type.MULASSIGN.ordinal()] = "*=";
        t[Type.DIVASSIGN.ordinal()] = "/=";
        t[Type.MODASSIGN.ordinal()] = "%=";

        t[Type.PLUS.ordinal()] = "+";
        t[Type.MINUS.ordinal()] = "-";
        t[Type.BANG.ordinal()] = "!";
        t[Type.ASTERISK.ordinal()] = "*";
        t[Type.SLASH.ordinal()] = "/";
        t[Type.MODULO.ordinal()] = "%";
        t[Type.AND.ordinal()] = "&";
        t[Type.CAPTURE.ordinal()] = "&";
        t[Type.LOGICALAND.ordinal()] = "&&";
        t[Type.LOGICALOR.ordinal()] = "||";

        t[Type.LT.ordinal()] = "<";
        t[Type.LTE.ordinal()] = "<=";
        t[Type.GT.ordinal()] = ">";
        t[Type.GTE.ordinal()] = ">=";
        t[Type.EQ.ordinal()] = "==";
        t[Type.NOTEQ.ordinal()] = "!=";
        t[Type.SPACESHIP.ordinal()] = "<=>";
        t[Type.LSHIFT.ordinal()] = "<<";

        t[Type.NEWLINE.ordinal()] = "NEWLINE";
        t[Type.COMMA.ordinal()] = ",";
        t[Type.SEMICOLON.ordinal()] = ";";
        t[Type.HASH.ordinal()] = "#";

        t[Type.DOT.ordinal()] = ".";
        t[Type.COLON.ordinal()] = ":";
        t[Type.LPAREN.ordinal()] = "(";
        t[Type.RPAREN.ordinal()] = ")";
        t[Type.LBRACE.ordinal()] = "{";
        t[Type.RBRACE.ordinal()] = "}";
        t[Type.LBRACKET.ordinal()] = "[";
        t[Type.RBRACKET.ordinal()] = "]";
        t[Type.PIPE.ordinal()] = "|";

        t[Type.SCOPE.ordinal()] = "::";
        t[Type.HASHROCKET.ordinal()] = "=>";
        t[Type.AT.ordinal()] = "@";

        t[Type.QMARK.ordinal()] = "?";
        t[Type.SYMBEG.ordinal()] = ":";

        t[Type.DEF.ordinal()] = "def";
        t[Type.SELF.ordinal()] = "self";
        t[Type.END.ordinal()] = "end";
        t[Type.UNLESS.ordinal()] = "unless";
        t[Type.IF.ordinal()] = "if";
        t[Type.THEN.ordinal()] = "then";
        t[Type.ELSE.ordinal()] = "else";
        t[Type.TRUE.ordinal()] = "true";
        t[Type.FALSE.ordinal()] = "false";
        t[Type.RETURN.ordinal()] = "return";
        t[Type.NIL.ordinal()] = "nil";
        t[Type.MODULE.ordinal()] = "module";
        t[Type.CLASS.ordinal()] = "class";
        t[Type.DO.ordinal()] = "do";
        t[Type.YIELD.ordinal()] = "yield";
        t[Type.BEGIN.ordinal()] = "begin";
        t[Type.RESCUE.ordinal()] = "rescue";
        t[Type.WHILE.ordinal()] = "while";
        t[Type.KEYWORD__FILE__.ordinal()] = "__FILE__";
        return t;
    }

    // go: token.keywords
    static Map<String, Type> keywords;

    // go: token.init
    // Go runs init() at package load; Java runs it when this class is first used.
    static {
        init();
    }

    static void init() {
        keywords = new java.util.HashMap<>();
        Type[] all = Type.values();
        for (int i = Type.keyword_beg.ordinal() + 1; i < Type.keyword_end.ordinal(); i++) {
            keywords.put(tokens[i], all[i]);
        }
    }

    // go: token.LookupIdent
    public static Type lookupIdent(String ident) {
        Type tok = keywords.get(ident);
        if (tok != null) {
            return tok;
        }
        // Like Go's indexing of an empty rune slice, an empty ident fails.
        if (Character.isUpperCase(ident.codePointAt(0))) {
            return Type.CONST;
        }
        return Type.IDENT;
    }

    // go: token.NewToken
    public static Token newToken(Type typ, String literal, int pos) {
        return new Token(typ, literal, pos);
    }
}
