package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.Self
public final class Self implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);

    // go: ast.Self.String
    @Override
    public String toString() {
        return token.literal();
    }

    // go: ast.Self.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.Self.literalNode
    @Override
    public void literalNode() {
    }

    // go: ast.Self.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.Self.End
    @Override
    public int end() {
        return token.pos() + 4;
    }

    // go: ast.Self.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }
}
