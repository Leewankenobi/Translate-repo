package ast;

import token.Token;

// go: ast.BlockCapture
public final class BlockCapture implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Identifier name;

    // go: ast.BlockCapture.expressionNode
    public void expressionNode() {
    }

    // go: ast.BlockCapture.literalNode
    public void literalNode() {
    }

    // go: ast.BlockCapture.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.BlockCapture.End
    public int end() {
        return name.end();
    }

    // go: ast.BlockCapture.String
    public String string() {
        return "&" + name.value;
    }

    // go: ast.BlockCapture.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
