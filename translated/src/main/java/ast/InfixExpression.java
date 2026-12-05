package ast;

import token.Token;
import token.TokenPackage;

// go: ast.InfixExpression
public final class InfixExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public Expression left;
    public String operator = "";
    public Expression right;

    // go: ast.InfixExpression.MustEvaluateRight
    public boolean mustEvaluateRight() {
        return token.type() != TokenPackage.LOGICALOR;
    }

    // go: ast.InfixExpression.IsControlExpression
    public boolean isControlExpression() {
        return token.type() == TokenPackage.LOGICALOR || token.type() == TokenPackage.LOGICALAND;
    }

    // go: ast.InfixExpression.expressionNode
    public void expressionNode() {
    }

    // go: ast.InfixExpression.Pos
    public int pos() {
        return left.pos();
    }

    // go: ast.InfixExpression.End
    public int end() {
        return right.end();
    }

    // go: ast.InfixExpression.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.InfixExpression.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append("(");
        out.append(left.string());
        out.append(" " + operator + " ");
        out.append(right.string());
        out.append(")");
        return out.toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
