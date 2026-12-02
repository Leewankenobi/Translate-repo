package ast;

import token.Token;
import java.util.List;

// go: ast.ContextCallExpression
public final class ContextCallExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public Expression context;
    public Identifier function;
    public List<Expression> arguments;
    public BlockExpression block;

    // go: ast.ContextCallExpression.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.ContextCallExpression.expressionNode");
    }

    // go: ast.ContextCallExpression.Pos
    public int pos() {
        throw new Error("TODO: ast.ContextCallExpression.Pos");
    }

    // go: ast.ContextCallExpression.End
    public int end() {
        throw new Error("TODO: ast.ContextCallExpression.End");
    }

    // go: ast.ContextCallExpression.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.ContextCallExpression.TokenLiteral");
    }

    // go: ast.ContextCallExpression.String
    public String string() {
        throw new Error("TODO: ast.ContextCallExpression.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
