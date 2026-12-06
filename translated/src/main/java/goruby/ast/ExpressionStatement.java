package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.ExpressionStatement
public final class ExpressionStatement implements Statement {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Expression expression;

    // go: ast.ExpressionStatement.String
    @Override
    public String toString() {
        if (expression != null) {
            return expression.toString();
        }
        return "";
    }

    // go: ast.ExpressionStatement.statementNode
    @Override
    public void statementNode() {}

    // go: ast.ExpressionStatement.Pos
    @Override
    public int pos() {
        return expression.pos();
    }

    // go: ast.ExpressionStatement.End
    @Override
    public int end() {
        return expression.end();
    }

    // go: ast.ExpressionStatement.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }
}
