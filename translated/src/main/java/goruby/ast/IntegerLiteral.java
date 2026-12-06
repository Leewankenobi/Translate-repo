package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.IntegerLiteral
public final class IntegerLiteral implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public long value = 0L;

    // go: ast.IntegerLiteral.expressionNode
    @Override
    public void expressionNode() {
        // no-op: marks the node as an expression
    }

    // go: ast.IntegerLiteral.literalNode
    @Override
    public void literalNode() {
        // no-op: marks the node as a literal
    }

    // go: ast.IntegerLiteral.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.IntegerLiteral.End
    @Override
    public int end() {
        return token.pos() + String.valueOf(value).length();
    }

    // go: ast.IntegerLiteral.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.IntegerLiteral.String
    @Override
    public String toString() {
        return String.valueOf(value);
    }
}
