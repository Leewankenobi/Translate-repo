package ast;

import token.Token;

// go: ast.ExpressionStatement
public final class ExpressionStatement implements Statement {
    public Token token = new Token(0, "", 0);
    public Expression expression;

    // go: ast.ExpressionStatement.String
    public String string() {
        throw new Error("TODO: ast.ExpressionStatement.String");
    }

    // go: ast.ExpressionStatement.statementNode
    public void statementNode() {
        throw new Error("TODO: ast.ExpressionStatement.statementNode");
    }

    // go: ast.ExpressionStatement.Pos
    public int pos() {
        throw new Error("TODO: ast.ExpressionStatement.Pos");
    }

    // go: ast.ExpressionStatement.End
    public int end() {
        throw new Error("TODO: ast.ExpressionStatement.End");
    }

    // go: ast.ExpressionStatement.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.ExpressionStatement.TokenLiteral");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
