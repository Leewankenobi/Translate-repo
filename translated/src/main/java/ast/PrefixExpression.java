package ast;

import token.Token;

// go: ast.PrefixExpression
public final class PrefixExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public String operator = "";
    public Expression right;

    // go: ast.PrefixExpression.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.PrefixExpression.expressionNode");
    }

    // go: ast.PrefixExpression.Pos
    public int pos() {
        throw new Error("TODO: ast.PrefixExpression.Pos");
    }

    // go: ast.PrefixExpression.End
    public int end() {
        throw new Error("TODO: ast.PrefixExpression.End");
    }

    // go: ast.PrefixExpression.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.PrefixExpression.TokenLiteral");
    }

    // go: ast.PrefixExpression.String
    public String string() {
        throw new Error("TODO: ast.PrefixExpression.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
