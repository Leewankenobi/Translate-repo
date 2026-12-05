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
    }

    // go: ast.LoopExpression.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.LoopExpression.End
    public int end() {
        return endToken.pos();
    }

    // go: ast.LoopExpression.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.LoopExpression.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append(token.literal());
        out.append(condition.string());
        out.append(" do ");
        out.append(block.string());
        out.append(" end");
        return out.toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
