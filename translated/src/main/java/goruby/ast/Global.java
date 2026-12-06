package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.Global
public final class Global implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public String value = "";

    // go: ast.Global.String
    @Override
    public String toString() {
        return value;
    }

    // go: ast.Global.expressionNode
    @Override
    public void expressionNode() {}

    // go: ast.Global.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.Global.End
    @Override
    public int end() {
        return token.pos() + value.length();
    }

    // go: ast.Global.literalNode
    @Override
    public void literalNode() {}

    // go: ast.Global.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }
}
