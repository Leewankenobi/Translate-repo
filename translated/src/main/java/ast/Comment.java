package ast;

import token.Token;

// go: ast.Comment
public final class Comment implements Statement, literal {
    public Token token = new Token(0, "", 0);
    public String value = "";

    // go: ast.Comment.statementNode
    public void statementNode() {
    }

    // go: ast.Comment.literalNode
    public void literalNode() {
    }

    // go: ast.Comment.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.Comment.End
    public int end() {
        return token.pos() + value.length();
    }

    // go: ast.Comment.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.Comment.String
    public String string() {
        return value;
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
