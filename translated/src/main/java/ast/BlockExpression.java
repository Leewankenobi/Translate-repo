package ast;

import token.Token;
import java.util.List;

// go: ast.BlockExpression
public final class BlockExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public Token endToken = new Token(0, "", 0);
    public List<FunctionParameter> parameters;
    public BlockStatement body;

    // go: ast.BlockExpression.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.BlockExpression.expressionNode");
    }

    // go: ast.BlockExpression.Pos
    public int pos() {
        throw new Error("TODO: ast.BlockExpression.Pos");
    }

    // go: ast.BlockExpression.End
    public int end() {
        throw new Error("TODO: ast.BlockExpression.End");
    }

    // go: ast.BlockExpression.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.BlockExpression.TokenLiteral");
    }

    // go: ast.BlockExpression.String
    public String string() {
        throw new Error("TODO: ast.BlockExpression.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
