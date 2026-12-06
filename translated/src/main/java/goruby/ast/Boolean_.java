package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.Boolean
public final class Boolean_ implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public boolean value = false;

    // go: ast.Boolean.expressionNode
    @Override
    public void expressionNode() {}

    // go: ast.Boolean.literalNode
    @Override
    public void literalNode() {}

    // go: ast.Boolean.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.Boolean.End
    @Override
    public int end() {
        return token.pos() + Boolean.toString(value).length();
    }

    // go: ast.Boolean.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.Boolean.String
    @Override
    public String toString() {
        return Boolean.toString(value);
    }
}
