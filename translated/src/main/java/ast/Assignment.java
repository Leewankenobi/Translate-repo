package ast;

import token.Token;

// go: ast.Assignment
public final class Assignment implements Expression {
    public Token token = new Token(0, "", 0);
    public Expression left;
    public Expression right;

    // go: ast.Assignment.String
    public String string() {
        return AstPackage.encloseInParensIfNeeded(left) + " = " + AstPackage.encloseInParensIfNeeded(right);
    }

    // go: ast.Assignment.expressionNode
    public void expressionNode() {
    }

    // go: ast.Assignment.Pos
    public int pos() {
        return left.pos();
    }

    // go: ast.Assignment.End
    public int end() {
        return right.end();
    }

    // go: ast.Assignment.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
