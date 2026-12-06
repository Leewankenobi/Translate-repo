package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.SymbolLiteral
public final class SymbolLiteral implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Expression value;

    // go: ast.SymbolLiteral.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.SymbolLiteral.literalNode
    @Override
    public void literalNode() {
    }

    // go: ast.SymbolLiteral.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.SymbolLiteral.End
    @Override
    public int end() {
        return value.end();
    }

    // go: ast.SymbolLiteral.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.SymbolLiteral.String
    @Override
    public String toString() {
        return ":" + value.toString();
    }
}
