package ast;

import token.Token;

// go: ast.StringLiteral
public final class StringLiteral implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public String value = "";

    // go: ast.StringLiteral.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.StringLiteral.expressionNode");
    }

    // go: ast.StringLiteral.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.StringLiteral.literalNode");
    }

    // go: ast.StringLiteral.Pos
    public int pos() {
        throw new Error("TODO: ast.StringLiteral.Pos");
    }

    // go: ast.StringLiteral.End
    public int end() {
        throw new Error("TODO: ast.StringLiteral.End");
    }

    // go: ast.StringLiteral.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.StringLiteral.TokenLiteral");
    }

    // go: ast.StringLiteral.String
    public String string() {
        throw new Error("TODO: ast.StringLiteral.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
