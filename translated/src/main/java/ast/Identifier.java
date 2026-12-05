package ast;

import token.Token;
import token.TokenPackage;

// go: ast.Identifier
public final class Identifier implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public String value = "";

    // go: ast.Identifier.String
    public String string() {
        return value;
    }

    // go: ast.Identifier.expressionNode
    public void expressionNode() {
    }

    // go: ast.Identifier.literalNode
    public void literalNode() {
    }

    // go: ast.Identifier.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.Identifier.End
    public int end() {
        return token.pos() + value.length();
    }

    // go: ast.Identifier.IsConstant
    public boolean isConstant() {
        return token.type() == TokenPackage.CONST;
    }

    // go: ast.Identifier.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
