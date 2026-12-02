package ast;

import token.Token;

// go: ast.LoopExpression
public final class LoopExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public Token endToken = new Token(0, "", 0);
    public Expression condition;
    public BlockStatement block;

    // go: ast.LoopExpression.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.LoopExpression.expressionNode");
    }

    // go: ast.LoopExpression.Pos
    public int pos() {
        throw new Error("TODO: ast.LoopExpression.Pos");
    }

    // go: ast.LoopExpression.End
    public int end() {
        throw new Error("TODO: ast.LoopExpression.End");
    }

    // go: ast.LoopExpression.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.LoopExpression.TokenLiteral");
    }

    // go: ast.LoopExpression.String
    public String string() {
        throw new Error("TODO: ast.LoopExpression.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
