package ast;

import token.Token;

// go: ast.Self
public final class Self implements Expression, literal {
    public Token token = new Token(0, "", 0);

    // go: ast.Self.String
    public String string() {
        throw new Error("TODO: ast.Self.String");
    }

    // go: ast.Self.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.Self.expressionNode");
    }

    // go: ast.Self.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.Self.literalNode");
    }

    // go: ast.Self.Pos
    public int pos() {
        throw new Error("TODO: ast.Self.Pos");
    }

    // go: ast.Self.End
    public int end() {
        throw new Error("TODO: ast.Self.End");
    }

    // go: ast.Self.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.Self.TokenLiteral");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
