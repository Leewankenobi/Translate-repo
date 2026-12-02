package token;

/** A known token with its literal representation. Value type: record gives equality, hashing and copy semantics. */
// go: token.Token
public record Token(int type, String literal, int pos) {

    // go: token.Token.IsLiteral
    public boolean isLiteral() {
        throw new Error("TODO: token.Token.IsLiteral");
    }

    // go: token.Token.IsOperator
    public boolean isOperator() {
        throw new Error("TODO: token.Token.IsOperator");
    }

    // go: token.Token.IsAssignOperator
    public boolean isAssignOperator() {
        throw new Error("TODO: token.Token.IsAssignOperator");
    }

    // go: token.Token.IsKeyword
    public boolean isKeyword() {
        throw new Error("TODO: token.Token.IsKeyword");
    }

    /** Go prints a Token with its Type via Type.String. */
    @Override
    public String toString() {
        return "{" + Type.string(type) + " " + literal + " " + pos + "}";
    }
}
