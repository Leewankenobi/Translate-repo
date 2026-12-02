package ast;

import token.Token;

// go: ast.ConditionalExpression
public final class ConditionalExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public Token endToken = new Token(0, "", 0);
    public Expression condition;
    public BlockStatement consequence;
    public BlockStatement alternative;

    // go: ast.ConditionalExpression.IsNegated
    public boolean isNegated() {
        throw new Error("TODO: ast.ConditionalExpression.IsNegated");
    }

    // go: ast.ConditionalExpression.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.ConditionalExpression.expressionNode");
    }

    // go: ast.ConditionalExpression.Pos
    public int pos() {
        throw new Error("TODO: ast.ConditionalExpression.Pos");
    }

    // go: ast.ConditionalExpression.End
    public int end() {
        throw new Error("TODO: ast.ConditionalExpression.End");
    }

    // go: ast.ConditionalExpression.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.ConditionalExpression.TokenLiteral");
    }

    // go: ast.ConditionalExpression.String
    public String string() {
        throw new Error("TODO: ast.ConditionalExpression.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
