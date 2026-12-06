package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.InfixExpression
public final class InfixExpression implements Expression {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Expression left;
    public String operator = "";
    public Expression right;

    // go: ast.InfixExpression.MustEvaluateRight
    public boolean mustEvaluateRight() {
        return token.type() != Type.LOGICALOR;
    }

    // go: ast.InfixExpression.IsControlExpression
    public boolean isControlExpression() {
        return token.type() == Type.LOGICALOR || token.type() == Type.LOGICALAND;
    }

    // go: ast.InfixExpression.expressionNode
    @Override
    public void expressionNode() {}

    // go: ast.InfixExpression.Pos
    @Override
    public int pos() {
        return left.pos();
    }

    // go: ast.InfixExpression.End
    @Override
    public int end() {
        return right.end();
    }

    // go: ast.InfixExpression.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.InfixExpression.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append("(");
        out.append(left.toString());
        out.append(" ").append(operator).append(" ");
        out.append(right.toString());
        out.append(")");
        return out.toString();
    }
}
