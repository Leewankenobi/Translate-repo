package ast;

import token.Token;

// go: ast.Global
public final class Global implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public String value = "";

    // go: ast.Global.String
    public String string() {
        throw new Error("TODO: ast.Global.String");
    }

    // go: ast.Global.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.Global.expressionNode");
    }

    // go: ast.Global.Pos
    public int pos() {
        throw new Error("TODO: ast.Global.Pos");
    }

    // go: ast.Global.End
    public int end() {
        throw new Error("TODO: ast.Global.End");
    }

    // go: ast.Global.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.Global.literalNode");
    }

    // go: ast.Global.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.Global.TokenLiteral");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
