package ast;

import token.Token;

// go: ast.Keyword__FILE__
public final class Keyword__FILE__ implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public String filename = "";

    // go: ast.Keyword__FILE__.String
    public String string() {
        return token.literal();
    }

    // go: ast.Keyword__FILE__.expressionNode
    public void expressionNode() {
    }

    // go: ast.Keyword__FILE__.literalNode
    public void literalNode() {
    }

    // go: ast.Keyword__FILE__.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.Keyword__FILE__.End
    public int end() {
        return token.pos() + 8;
    }

    // go: ast.Keyword__FILE__.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
