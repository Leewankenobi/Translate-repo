package ast;

import token.Token;

// go: ast.Boolean
public final class Boolean_ implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public boolean value = false;

    // go: ast.Boolean.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.Boolean.expressionNode");
    }

    // go: ast.Boolean.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.Boolean.literalNode");
    }

    // go: ast.Boolean.Pos
    public int pos() {
        throw new Error("TODO: ast.Boolean.Pos");
    }

    // go: ast.Boolean.End
    public int end() {
        throw new Error("TODO: ast.Boolean.End");
    }

    // go: ast.Boolean.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.Boolean.TokenLiteral");
    }

    // go: ast.Boolean.String
    public String string() {
        throw new Error("TODO: ast.Boolean.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
