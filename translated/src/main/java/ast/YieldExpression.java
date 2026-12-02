package ast;

import token.Token;
import java.util.List;

// go: ast.YieldExpression
public final class YieldExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public List<Expression> arguments;

    // go: ast.YieldExpression.String
    public String string() {
        throw new Error("TODO: ast.YieldExpression.String");
    }

    // go: ast.YieldExpression.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.YieldExpression.expressionNode");
    }

    // go: ast.YieldExpression.Pos
    public int pos() {
        throw new Error("TODO: ast.YieldExpression.Pos");
    }

    // go: ast.YieldExpression.End
    public int end() {
        throw new Error("TODO: ast.YieldExpression.End");
    }

    // go: ast.YieldExpression.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.YieldExpression.TokenLiteral");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
