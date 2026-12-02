package ast;

import token.Token;

// go: ast.Nil
public final class Nil implements Expression, literal {
    public Token token = new Token(0, "", 0);

    // go: ast.Nil.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.Nil.expressionNode");
    }

    // go: ast.Nil.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.Nil.literalNode");
    }

    // go: ast.Nil.Pos
    public int pos() {
        throw new Error("TODO: ast.Nil.Pos");
    }

    // go: ast.Nil.End
    public int end() {
        throw new Error("TODO: ast.Nil.End");
    }

    // go: ast.Nil.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.Nil.TokenLiteral");
    }

    // go: ast.Nil.String
    public String string() {
        throw new Error("TODO: ast.Nil.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
