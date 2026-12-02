package ast;

import token.Token;
import java.util.List;

// go: ast.BlockStatement
public final class BlockStatement implements Statement {
    public Token token = new Token(0, "", 0);
    public Token endToken = new Token(0, "", 0);
    public List<Statement> statements;

    // go: ast.BlockStatement.statementNode
    public void statementNode() {
        throw new Error("TODO: ast.BlockStatement.statementNode");
    }

    // go: ast.BlockStatement.Pos
    public int pos() {
        throw new Error("TODO: ast.BlockStatement.Pos");
    }

    // go: ast.BlockStatement.End
    public int end() {
        throw new Error("TODO: ast.BlockStatement.End");
    }

    // go: ast.BlockStatement.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.BlockStatement.TokenLiteral");
    }

    // go: ast.BlockStatement.String
    public String string() {
        throw new Error("TODO: ast.BlockStatement.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
