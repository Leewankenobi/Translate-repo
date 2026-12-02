package token;

/** Go named int type {@code Type}: a token type is a plain int; its methods are static functions taking the value. */
// go: token.Type
public final class Type {
    private Type() {}

    // go: token.Type.String
    public static String string(int tok) {
        throw new Error("TODO: token.Type.String");
    }

    // go: token.Type.IsLiteral
    public static boolean isLiteral(int tok) {
        throw new Error("TODO: token.Type.IsLiteral");
    }

    // go: token.Type.IsOperator
    public static boolean isOperator(int tok) {
        throw new Error("TODO: token.Type.IsOperator");
    }

    // go: token.Type.IsAssignOperator
    public static boolean isAssignOperator(int tok) {
        throw new Error("TODO: token.Type.IsAssignOperator");
    }

    // go: token.Type.IsKeyword
    public static boolean isKeyword(int tok) {
        throw new Error("TODO: token.Type.IsKeyword");
    }
}
