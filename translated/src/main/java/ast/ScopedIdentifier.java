package ast;

import token.Token;

// go: ast.ScopedIdentifier
public final class ScopedIdentifier implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Identifier outer;
    public Expression inner;

    // go: ast.ScopedIdentifier.String
    public String string() {
        return outer.string() + token.literal() + inner.string();
    }

    // go: ast.ScopedIdentifier.expressionNode
    public void expressionNode() {
    }

    // go: ast.ScopedIdentifier.literalNode
    public void literalNode() {
    }

    // go: ast.ScopedIdentifier.Pos
    public int pos() {
        return outer.pos();
    }

    // go: ast.ScopedIdentifier.End
    public int end() {
        return inner.end();
    }

    // go: ast.ScopedIdentifier.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
