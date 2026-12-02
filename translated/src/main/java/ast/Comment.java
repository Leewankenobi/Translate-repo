package ast;

import token.Token;

// go: ast.Comment
public final class Comment implements Statement, literal {
    public Token token = new Token(0, "", 0);
    public String value = "";

    // go: ast.Comment.statementNode
    public void statementNode() {
        throw new Error("TODO: ast.Comment.statementNode");
    }

    // go: ast.Comment.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.Comment.literalNode");
    }

    // go: ast.Comment.Pos
    public int pos() {
        throw new Error("TODO: ast.Comment.Pos");
    }

    // go: ast.Comment.End
    public int end() {
        throw new Error("TODO: ast.Comment.End");
    }

    // go: ast.Comment.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.Comment.TokenLiteral");
    }

    // go: ast.Comment.String
    public String string() {
        throw new Error("TODO: ast.Comment.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
