package ast;

import token.Token;

// go: ast.Assignment
public final class Assignment implements Expression {
    public Token token = new Token(0, "", 0);
    public Expression left;
    public Expression right;

    // go: ast.Assignment.String
    public String string() {
        throw new Error("TODO: ast.Assignment.String");
    }

    // go: ast.Assignment.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.Assignment.expressionNode");
    }

    // go: ast.Assignment.Pos
    public int pos() {
        throw new Error("TODO: ast.Assignment.Pos");
    }

    // go: ast.Assignment.End
    public int end() {
        throw new Error("TODO: ast.Assignment.End");
    }

    // go: ast.Assignment.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.Assignment.TokenLiteral");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
