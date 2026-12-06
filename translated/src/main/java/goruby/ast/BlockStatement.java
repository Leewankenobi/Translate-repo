package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;
import java.util.ArrayList;
import java.util.List;

// go: ast.BlockStatement
public final class BlockStatement implements Statement {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Token endToken = new Token(Type.ILLEGAL, "", 0);
    public List<Statement> statements = new ArrayList<>();

    // go: ast.BlockStatement.statementNode
    @Override
    public void statementNode() {
    }

    // go: ast.BlockStatement.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.BlockStatement.End
    @Override
    public int end() {
        return endToken.pos();
    }

    // go: ast.BlockStatement.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.BlockStatement.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        for (Statement s : statements) {
            if (s != null) {
                out.append(s.toString());
            }
        }
        return out.toString();
    }
}
