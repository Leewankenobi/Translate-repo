package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.LoopExpression
public final class LoopExpression implements Expression {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Token endToken = new Token(Type.ILLEGAL, "", 0);
    public Expression condition;
    public BlockStatement block;

    // go: ast.LoopExpression.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.LoopExpression.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.LoopExpression.End
    @Override
    public int end() {
        return endToken.pos();
    }

    // go: ast.LoopExpression.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.LoopExpression.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(token.literal());
        out.append(condition.toString());
        out.append(" do ");
        out.append(block.toString());
        out.append(" end");
        return out.toString();
    }
}
