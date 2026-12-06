package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.ScopedIdentifier
public final class ScopedIdentifier implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Identifier outer;
    public Expression inner;

    // go: ast.ScopedIdentifier.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(outer.toString());
        out.append(token.literal());
        out.append(inner.toString());
        return out.toString();
    }

    // go: ast.ScopedIdentifier.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.ScopedIdentifier.literalNode
    @Override
    public void literalNode() {
    }

    // go: ast.ScopedIdentifier.Pos
    @Override
    public int pos() {
        return outer.pos();
    }

    // go: ast.ScopedIdentifier.End
    @Override
    public int end() {
        return inner.end();
    }

    // go: ast.ScopedIdentifier.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }
}
