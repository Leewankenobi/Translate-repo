package ast;

import token.Token;

// go: ast.IntegerLiteral
public final class IntegerLiteral implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public long value = 0;

    // go: ast.IntegerLiteral.expressionNode
    public void expressionNode() {
    }

    // go: ast.IntegerLiteral.literalNode
    public void literalNode() {
    }

    // go: ast.IntegerLiteral.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.IntegerLiteral.End
    public int end() {
        return token.pos() + string().length();
    }

    // go: ast.IntegerLiteral.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.IntegerLiteral.String
    public String string() {
        return Long.toString(value);
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
