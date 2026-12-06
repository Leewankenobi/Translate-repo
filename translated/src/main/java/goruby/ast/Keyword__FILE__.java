package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.Keyword__FILE__
public final class Keyword__FILE__ implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public String filename = "";

    // go: ast.Keyword__FILE__.String
    @Override
    public String toString() {
        return token.literal();
    }

    // go: ast.Keyword__FILE__.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.Keyword__FILE__.literalNode
    @Override
    public void literalNode() {
    }

    // go: ast.Keyword__FILE__.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.Keyword__FILE__.End
    @Override
    public int end() {
        return token.pos() + "__FILE__".length();
    }

    // go: ast.Keyword__FILE__.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }
}
