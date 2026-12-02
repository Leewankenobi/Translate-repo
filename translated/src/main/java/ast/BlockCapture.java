package ast;

import token.Token;

// go: ast.BlockCapture
public final class BlockCapture implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Identifier name;

    // go: ast.BlockCapture.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.BlockCapture.expressionNode");
    }

    // go: ast.BlockCapture.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.BlockCapture.literalNode");
    }

    // go: ast.BlockCapture.Pos
    public int pos() {
        throw new Error("TODO: ast.BlockCapture.Pos");
    }

    // go: ast.BlockCapture.End
    public int end() {
        throw new Error("TODO: ast.BlockCapture.End");
    }

    // go: ast.BlockCapture.String
    public String string() {
        throw new Error("TODO: ast.BlockCapture.String");
    }

    // go: ast.BlockCapture.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.BlockCapture.TokenLiteral");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
