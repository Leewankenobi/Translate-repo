package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.BlockCapture
public final class BlockCapture implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Identifier name;

    // go: ast.BlockCapture.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.BlockCapture.literalNode
    @Override
    public void literalNode() {
    }

    // go: ast.BlockCapture.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.BlockCapture.End
    @Override
    public int end() {
        return name.end();
    }

    // go: ast.BlockCapture.String
    @Override
    public String toString() {
        return "&" + name.value;
    }

    // go: ast.BlockCapture.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }
}
