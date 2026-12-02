package ast;

import token.Token;

// go: ast.IndexExpression
public final class IndexExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public Expression left;
    public Expression index;
    public Expression length;

    // go: ast.IndexExpression.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.IndexExpression.expressionNode");
    }

    // go: ast.IndexExpression.Pos
    public int pos() {
        throw new Error("TODO: ast.IndexExpression.Pos");
    }

    // go: ast.IndexExpression.End
    public int end() {
        throw new Error("TODO: ast.IndexExpression.End");
    }

    // go: ast.IndexExpression.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.IndexExpression.TokenLiteral");
    }

    // go: ast.IndexExpression.String
    public String string() {
        throw new Error("TODO: ast.IndexExpression.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
