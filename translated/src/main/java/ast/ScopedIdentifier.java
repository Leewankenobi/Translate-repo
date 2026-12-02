package ast;

import token.Token;

// go: ast.ScopedIdentifier
public final class ScopedIdentifier implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Identifier outer;
    public Expression inner;

    // go: ast.ScopedIdentifier.String
    public String string() {
        throw new Error("TODO: ast.ScopedIdentifier.String");
    }

    // go: ast.ScopedIdentifier.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.ScopedIdentifier.expressionNode");
    }

    // go: ast.ScopedIdentifier.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.ScopedIdentifier.literalNode");
    }

    // go: ast.ScopedIdentifier.Pos
    public int pos() {
        throw new Error("TODO: ast.ScopedIdentifier.Pos");
    }

    // go: ast.ScopedIdentifier.End
    public int end() {
        throw new Error("TODO: ast.ScopedIdentifier.End");
    }

    // go: ast.ScopedIdentifier.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.ScopedIdentifier.TokenLiteral");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
