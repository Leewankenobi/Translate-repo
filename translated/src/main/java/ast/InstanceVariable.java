package ast;

import token.Token;

// go: ast.InstanceVariable
public final class InstanceVariable implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Identifier name;

    // go: ast.InstanceVariable.String
    public String string() {
        throw new Error("TODO: ast.InstanceVariable.String");
    }

    // go: ast.InstanceVariable.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.InstanceVariable.literalNode");
    }

    // go: ast.InstanceVariable.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.InstanceVariable.expressionNode");
    }

    // go: ast.InstanceVariable.Pos
    public int pos() {
        throw new Error("TODO: ast.InstanceVariable.Pos");
    }

    // go: ast.InstanceVariable.End
    public int end() {
        throw new Error("TODO: ast.InstanceVariable.End");
    }

    // go: ast.InstanceVariable.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.InstanceVariable.TokenLiteral");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
