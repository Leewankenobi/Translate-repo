package ast;

import token.Token;

// go: ast.Keyword__FILE__
public final class Keyword__FILE__ implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public String filename = "";

    // go: ast.Keyword__FILE__.String
    public String string() {
        throw new Error("TODO: ast.Keyword__FILE__.String");
    }

    // go: ast.Keyword__FILE__.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.Keyword__FILE__.expressionNode");
    }

    // go: ast.Keyword__FILE__.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.Keyword__FILE__.literalNode");
    }

    // go: ast.Keyword__FILE__.Pos
    public int pos() {
        throw new Error("TODO: ast.Keyword__FILE__.Pos");
    }

    // go: ast.Keyword__FILE__.End
    public int end() {
        throw new Error("TODO: ast.Keyword__FILE__.End");
    }

    // go: ast.Keyword__FILE__.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.Keyword__FILE__.TokenLiteral");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
