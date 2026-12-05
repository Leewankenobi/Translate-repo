package ast;

import token.Token;

// go: ast.Nil
public final class Nil implements Expression, literal {
    public Token token = new Token(0, "", 0);

    // go: ast.Nil.expressionNode
    public void expressionNode() {
    }

    // go: ast.Nil.literalNode
    public void literalNode() {
    }

    // go: ast.Nil.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.Nil.End
    public int end() {
        return token.pos() + 3;
    }

    // go: ast.Nil.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.Nil.String
    public String string() {
        return "nil";
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
