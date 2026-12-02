package ast;

import token.Token;

// go: ast.SymbolLiteral
public final class SymbolLiteral implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Expression value;

    // go: ast.SymbolLiteral.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.SymbolLiteral.expressionNode");
    }

    // go: ast.SymbolLiteral.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.SymbolLiteral.literalNode");
    }

    // go: ast.SymbolLiteral.Pos
    public int pos() {
        throw new Error("TODO: ast.SymbolLiteral.Pos");
    }

    // go: ast.SymbolLiteral.End
    public int end() {
        throw new Error("TODO: ast.SymbolLiteral.End");
    }

    // go: ast.SymbolLiteral.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.SymbolLiteral.TokenLiteral");
    }

    // go: ast.SymbolLiteral.String
    public String string() {
        throw new Error("TODO: ast.SymbolLiteral.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
