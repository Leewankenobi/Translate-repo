package ast;

import token.Token;

// go: ast.SymbolLiteral
public final class SymbolLiteral implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Expression value;

    // go: ast.SymbolLiteral.expressionNode
    public void expressionNode() {
    }

    // go: ast.SymbolLiteral.literalNode
    public void literalNode() {
    }

    // go: ast.SymbolLiteral.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.SymbolLiteral.End
    public int end() {
        return value.end();
    }

    // go: ast.SymbolLiteral.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.SymbolLiteral.String
    public String string() {
        return ":" + value.string();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
