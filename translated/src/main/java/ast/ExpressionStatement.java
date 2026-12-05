package ast;

import token.Token;

// go: ast.ExpressionStatement
public final class ExpressionStatement implements Statement {
    public Token token = new Token(0, "", 0);
    public Expression expression;

    // go: ast.ExpressionStatement.String
    public String string() {
        if (expression != null) {
            return expression.string();
        }
        return "";
    }

    // go: ast.ExpressionStatement.statementNode
    public void statementNode() {
    }

    // go: ast.ExpressionStatement.Pos
    public int pos() {
        return expression.pos();
    }

    // go: ast.ExpressionStatement.End
    public int end() {
        return expression.end();
    }

    // go: ast.ExpressionStatement.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
