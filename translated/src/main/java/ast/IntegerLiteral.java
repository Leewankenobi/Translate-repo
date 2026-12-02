package ast;

import token.Token;

// go: ast.IntegerLiteral
public final class IntegerLiteral implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public long value = 0;

    // go: ast.IntegerLiteral.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.IntegerLiteral.expressionNode");
    }

    // go: ast.IntegerLiteral.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.IntegerLiteral.literalNode");
    }

    // go: ast.IntegerLiteral.Pos
    public int pos() {
        throw new Error("TODO: ast.IntegerLiteral.Pos");
    }

    // go: ast.IntegerLiteral.End
    public int end() {
        throw new Error("TODO: ast.IntegerLiteral.End");
    }

    // go: ast.IntegerLiteral.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.IntegerLiteral.TokenLiteral");
    }

    // go: ast.IntegerLiteral.String
    public String string() {
        throw new Error("TODO: ast.IntegerLiteral.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
