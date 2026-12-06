package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.StringLiteral
public final class StringLiteral implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public String value = "";

    // go: ast.StringLiteral.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.StringLiteral.literalNode
    @Override
    public void literalNode() {
    }

    // go: ast.StringLiteral.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.StringLiteral.End
    @Override
    public int end() {
        // Go uses the UTF-8 byte length of Value; Java uses char indexes (accepted deviation, identical for ASCII).
        return token.pos() + value.length();
    }

    // go: ast.StringLiteral.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.StringLiteral.String
    @Override
    public String toString() {
        return value;
    }
}
