package token;

/** Go named int type {@code Type}: a token type is a plain int; its methods are static functions taking the value. */
// go: token.Type
public final class Type {
    private Type() {}

    // go: token.Type.String
    public static String string(int tok) {
        String s = "";
        if (0 <= tok && tok < TokenPackage.tokens.length) {
            s = TokenPackage.tokens[tok];
        }
        if (s.isEmpty()) {
            s = "token(" + Integer.toString(tok) + ")";
        }
        return s;
    }

    // go: token.Type.IsLiteral
    public static boolean isLiteral(int tok) {
        return TokenPackage.LITERAL_BEG < tok && tok < TokenPackage.LITERAL_END;
    }

    // go: token.Type.IsOperator
    public static boolean isOperator(int tok) {
        return TokenPackage.OPERATOR_BEG < tok && tok < TokenPackage.OPERATOR_END;
    }

    // go: token.Type.IsAssignOperator
    public static boolean isAssignOperator(int tok) {
        return TokenPackage.OPERATOR_ASSIGN_BEG < tok && tok < TokenPackage.OPERATOR_ASSIGN_END;
    }

    // go: token.Type.IsKeyword
    public static boolean isKeyword(int tok) {
        return TokenPackage.KEYWORD_BEG < tok && tok < TokenPackage.KEYWORD_END;
    }
}
