package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.PrefixExpression
public final class PrefixExpression implements Expression {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public String operator = "";
    public Expression right;

    // go: ast.PrefixExpression.expressionNode
    @Override
    public void expressionNode() {}

    // go: ast.PrefixExpression.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.PrefixExpression.End
    @Override
    public int end() {
        return right.end();
    }

    // go: ast.PrefixExpression.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.PrefixExpression.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append("(");
        out.append(operator);
        out.append(right.toString());
        out.append(")");
        return out.toString();
    }
}
