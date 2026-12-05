package ast;

import token.Token;

// go: ast.ReturnStatement
public final class ReturnStatement implements Statement {
    public Token token = new Token(0, "", 0);
    public Expression returnValue;

    // go: ast.ReturnStatement.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append(tokenLiteral()).append(" ");
        if (returnValue != null) {
            out.append(returnValue.string());
        }
        return out.toString();
    }

    // go: ast.ReturnStatement.statementNode
    public void statementNode() {
    }

    // go: ast.ReturnStatement.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.ReturnStatement.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.ReturnStatement.End
    public int end() {
        return returnValue.end();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
