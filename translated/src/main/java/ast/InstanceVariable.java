package ast;

import token.Token;

// go: ast.InstanceVariable
public final class InstanceVariable implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Identifier name;

    // go: ast.InstanceVariable.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append(token.literal());
        out.append(name.string());
        return out.toString();
    }

    // go: ast.InstanceVariable.literalNode
    public void literalNode() {
    }

    // go: ast.InstanceVariable.expressionNode
    public void expressionNode() {
    }

    // go: ast.InstanceVariable.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.InstanceVariable.End
    public int end() {
        return name.end();
    }

    // go: ast.InstanceVariable.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
