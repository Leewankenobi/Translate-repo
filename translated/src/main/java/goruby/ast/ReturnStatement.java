package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.ReturnStatement
public final class ReturnStatement implements Statement {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Expression returnValue;

    // go: ast.ReturnStatement.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(tokenLiteral()).append(" ");
        if (returnValue != null) {
            out.append(returnValue.toString());
        }
        return out.toString();
    }

    // go: ast.ReturnStatement.statementNode
    @Override
    public void statementNode() {}

    // go: ast.ReturnStatement.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.ReturnStatement.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.ReturnStatement.End
    @Override
    public int end() {
        return returnValue.end();
    }
}
