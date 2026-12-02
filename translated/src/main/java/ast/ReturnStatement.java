package ast;

import token.Token;

// go: ast.ReturnStatement
public final class ReturnStatement implements Statement {
    public Token token = new Token(0, "", 0);
    public Expression returnValue;

    // go: ast.ReturnStatement.String
    public String string() {
        throw new Error("TODO: ast.ReturnStatement.String");
    }

    // go: ast.ReturnStatement.statementNode
    public void statementNode() {
        throw new Error("TODO: ast.ReturnStatement.statementNode");
    }

    // go: ast.ReturnStatement.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.ReturnStatement.TokenLiteral");
    }

    // go: ast.ReturnStatement.Pos
    public int pos() {
        throw new Error("TODO: ast.ReturnStatement.Pos");
    }

    // go: ast.ReturnStatement.End
    public int end() {
        throw new Error("TODO: ast.ReturnStatement.End");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
