package ast;

import token.Token;

// go: ast.ClassExpression
public final class ClassExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public Token endToken = new Token(0, "", 0);
    public Identifier name;
    public Identifier superClass;
    public BlockStatement body;

    // go: ast.ClassExpression.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.ClassExpression.expressionNode");
    }

    // go: ast.ClassExpression.Pos
    public int pos() {
        throw new Error("TODO: ast.ClassExpression.Pos");
    }

    // go: ast.ClassExpression.End
    public int end() {
        throw new Error("TODO: ast.ClassExpression.End");
    }

    // go: ast.ClassExpression.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.ClassExpression.TokenLiteral");
    }

    // go: ast.ClassExpression.String
    public String string() {
        throw new Error("TODO: ast.ClassExpression.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
