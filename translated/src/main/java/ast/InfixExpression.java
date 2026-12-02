package ast;

import token.Token;

// go: ast.InfixExpression
public final class InfixExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public Expression left;
    public String operator = "";
    public Expression right;

    // go: ast.InfixExpression.MustEvaluateRight
    public boolean mustEvaluateRight() {
        throw new Error("TODO: ast.InfixExpression.MustEvaluateRight");
    }

    // go: ast.InfixExpression.IsControlExpression
    public boolean isControlExpression() {
        throw new Error("TODO: ast.InfixExpression.IsControlExpression");
    }

    // go: ast.InfixExpression.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.InfixExpression.expressionNode");
    }

    // go: ast.InfixExpression.Pos
    public int pos() {
        throw new Error("TODO: ast.InfixExpression.Pos");
    }

    // go: ast.InfixExpression.End
    public int end() {
        throw new Error("TODO: ast.InfixExpression.End");
    }

    // go: ast.InfixExpression.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.InfixExpression.TokenLiteral");
    }

    // go: ast.InfixExpression.String
    public String string() {
        throw new Error("TODO: ast.InfixExpression.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
