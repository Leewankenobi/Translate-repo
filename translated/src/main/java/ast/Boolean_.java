package ast;

import token.Token;

// go: ast.Boolean
public final class Boolean_ implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public boolean value = false;

    // go: ast.Boolean.expressionNode
    public void expressionNode() {
    }

    // go: ast.Boolean.literalNode
    public void literalNode() {
    }

    // go: ast.Boolean.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.Boolean.End
    public int end() {
        return token.pos() + string().length();
    }

    // go: ast.Boolean.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.Boolean.String
    public String string() {
        return String.valueOf(value);
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
