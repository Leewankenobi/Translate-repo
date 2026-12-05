package ast;

import token.Token;
import token.TokenPackage;

// go: ast.ConditionalExpression
public final class ConditionalExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public Token endToken = new Token(0, "", 0);
    public Expression condition;
    public BlockStatement consequence;
    public BlockStatement alternative;

    // go: ast.ConditionalExpression.IsNegated
    public boolean isNegated() {
        return token.type() == TokenPackage.UNLESS;
    }

    // go: ast.ConditionalExpression.expressionNode
    public void expressionNode() {
    }

    // go: ast.ConditionalExpression.Pos
    public int pos() {
        if (endToken.type() == TokenPackage.ILLEGAL) {
            return consequence.pos();
        }
        return token.pos();
    }

    // go: ast.ConditionalExpression.End
    public int end() {
        if (endToken.type() == TokenPackage.ILLEGAL) {
            return consequence.pos();
        }
        return endToken.pos();
    }

    // go: ast.ConditionalExpression.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.ConditionalExpression.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append(token.literal());
        out.append(condition.string());
        out.append(" ");
        out.append(consequence.string());
        if (alternative != null) {
            out.append("else ");
            out.append(alternative.string());
        }
        out.append(" end");
        return out.toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
