package ast;

import token.Token;

// go: ast.StringLiteral
public final class StringLiteral implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public String value = "";

    // go: ast.StringLiteral.expressionNode
    public void expressionNode() {
    }

    // go: ast.StringLiteral.literalNode
    public void literalNode() {
    }

    // go: ast.StringLiteral.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.StringLiteral.End
    public int end() {
        return token.pos() + value.length();
    }

    // go: ast.StringLiteral.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.StringLiteral.String
    public String string() {
        return value;
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
