package ast;

import token.Token;

// go: ast.Self
public final class Self implements Expression, literal {
    public Token token = new Token(0, "", 0);

    // go: ast.Self.String
    public String string() {
        return token.literal();
    }

    // go: ast.Self.expressionNode
    public void expressionNode() {
    }

    // go: ast.Self.literalNode
    public void literalNode() {
    }

    // go: ast.Self.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.Self.End
    public int end() {
        return token.pos() + "self".length();
    }

    // go: ast.Self.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
