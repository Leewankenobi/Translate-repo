package token;

/** A known token with its literal representation. Value type: record gives equality, hashing and copy semantics. */
// go: token.Token
public record Token(int type, String literal, int pos) {

    // go: token.Token.IsLiteral
    public boolean isLiteral() {
        return Type.isLiteral(type);
    }

    // go: token.Token.IsOperator
    public boolean isOperator() {
        return Type.isOperator(type);
    }

    // go: token.Token.IsAssignOperator
    public boolean isAssignOperator() {
        return Type.isAssignOperator(type);
    }

    // go: token.Token.IsKeyword
    public boolean isKeyword() {
        return Type.isKeyword(type);
    }

    /** Go prints a Token with its Type via Type.String. */
    @Override
    public String toString() {
        return "{" + Type.string(type) + " " + literal + " " + pos + "}";
    }
}
