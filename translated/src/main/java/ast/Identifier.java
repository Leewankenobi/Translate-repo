package ast;

import token.Token;

// go: ast.Identifier
public final class Identifier implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public String value = "";

    // go: ast.Identifier.String
    public String string() {
        throw new Error("TODO: ast.Identifier.String");
    }

    // go: ast.Identifier.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.Identifier.expressionNode");
    }

    // go: ast.Identifier.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.Identifier.literalNode");
    }

    // go: ast.Identifier.Pos
    public int pos() {
        throw new Error("TODO: ast.Identifier.Pos");
    }

    // go: ast.Identifier.End
    public int end() {
        throw new Error("TODO: ast.Identifier.End");
    }

    // go: ast.Identifier.IsConstant
    public boolean isConstant() {
        throw new Error("TODO: ast.Identifier.IsConstant");
    }

    // go: ast.Identifier.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.Identifier.TokenLiteral");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
