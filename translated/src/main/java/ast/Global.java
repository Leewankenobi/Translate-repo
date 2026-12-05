package ast;

import token.Token;

// go: ast.Global
public final class Global implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public String value = "";

    // go: ast.Global.String
    public String string() {
        return value;
    }

    // go: ast.Global.expressionNode
    public void expressionNode() {
    }

    // go: ast.Global.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.Global.End
    public int end() {
        return token.pos() + value.length();
    }

    // go: ast.Global.literalNode
    public void literalNode() {
    }

    // go: ast.Global.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
