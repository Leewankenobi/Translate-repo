package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.ConditionalExpression
public final class ConditionalExpression implements Expression {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Token endToken = new Token(Type.ILLEGAL, "", 0);
    public Expression condition;
    public BlockStatement consequence;
    public BlockStatement alternative;

    // go: ast.ConditionalExpression.IsNegated
    public boolean isNegated() {
        return token.type() == Type.UNLESS;
    }

    // go: ast.ConditionalExpression.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.ConditionalExpression.Pos
    @Override
    public int pos() {
        if (endToken.type() == Type.ILLEGAL) {
            return consequence.pos();
        }
        return token.pos();
    }

    // go: ast.ConditionalExpression.End
    @Override
    public int end() {
        if (endToken.type() == Type.ILLEGAL) {
            return consequence.pos();
        }
        return endToken.pos();
    }

    // go: ast.ConditionalExpression.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.ConditionalExpression.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(token.literal());
        out.append(condition.toString());
        out.append(" ");
        out.append(consequence.toString());
        if (alternative != null) {
            out.append("else ");
            out.append(alternative.toString());
        }
        out.append(" end");
        return out.toString();
    }
}
