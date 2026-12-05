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
    }

    // go: ast.BlockStatement.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.BlockStatement.End
    public int end() {
        return endToken.pos();
    }

    // go: ast.BlockStatement.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.BlockStatement.String
    public String string() {
        StringBuilder out = new StringBuilder();
        if (statements != null) {
            for (Statement s : statements) {
                if (s != null) {
                    out.append(s.string());
                }
            }
        }
        return out.toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
