package goruby.token;

/** A Token represents a known token with its literal representation. */
// go: token.Token
public record Token(Type type, String literal, int pos) {

    // go: token.Token.IsLiteral
    public boolean isLiteral() {
        return type.isLiteral();
    }

    // go: token.Token.IsOperator
    public boolean isOperator() {
        return type.isOperator();
    }

    // go: token.Token.IsAssignOperator
    public boolean isAssignOperator() {
        return type.isAssignOperator();
    }

    // go: token.Token.IsKeyword
    public boolean isKeyword() {
        return type.isKeyword();
    }
}
