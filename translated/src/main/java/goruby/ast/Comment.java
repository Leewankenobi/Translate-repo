package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.Comment
public final class Comment implements Statement, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public String value = "";

    // go: ast.Comment.statementNode
    @Override
    public void statementNode() {
    }

    // go: ast.Comment.literalNode
    @Override
    public void literalNode() {
    }

    // go: ast.Comment.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.Comment.End
    @Override
    public int end() {
        return token.pos() + value.length();
    }

    // go: ast.Comment.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.Comment.String
    @Override
    public String toString() {
        return value;
    }
}
