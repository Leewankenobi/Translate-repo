package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.Nil
public final class Nil implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);

    // go: ast.Nil.expressionNode
    @Override
    public void expressionNode() {}

    // go: ast.Nil.literalNode
    @Override
    public void literalNode() {}

    // go: ast.Nil.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.Nil.End
    @Override
    public int end() {
        return token.pos() + 3;
    }

    // go: ast.Nil.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.Nil.String
    @Override
    public String toString() {
        return "nil";
    }
}
