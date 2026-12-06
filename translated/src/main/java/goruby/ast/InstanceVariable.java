package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.InstanceVariable
public final class InstanceVariable implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Identifier name;

    // go: ast.InstanceVariable.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(token.literal());
        out.append(name.toString());
        return out.toString();
    }

    // go: ast.InstanceVariable.literalNode
    @Override
    public void literalNode() {
    }

    // go: ast.InstanceVariable.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.InstanceVariable.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.InstanceVariable.End
    @Override
    public int end() {
        return name.end();
    }

    // go: ast.InstanceVariable.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }
}
