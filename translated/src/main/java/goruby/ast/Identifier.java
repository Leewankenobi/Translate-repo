package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.Identifier
public final class Identifier implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public String value = "";

    // go: ast.Identifier.String
    @Override
    public String toString() {
        return value;
    }

    // go: ast.Identifier.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.Identifier.literalNode
    @Override
    public void literalNode() {
    }

    // go: ast.Identifier.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.Identifier.End
    @Override
    public int end() {
        return token.pos() + value.length();
    }

    // go: ast.Identifier.IsConstant
    public boolean isConstant() {
        return token.type() == Type.CONST;
    }

    // go: ast.Identifier.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }
}
