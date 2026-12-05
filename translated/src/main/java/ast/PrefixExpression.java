package ast;

import token.Token;

// go: ast.PrefixExpression
public final class PrefixExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public String operator = "";
    public Expression right;

    // go: ast.PrefixExpression.expressionNode
    public void expressionNode() {
    }

    // go: ast.PrefixExpression.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.PrefixExpression.End
    public int end() {
        return right.end();
    }

    // go: ast.PrefixExpression.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.PrefixExpression.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append("(");
        out.append(operator);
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
