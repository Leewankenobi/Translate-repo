package ast;

import token.Token;

// go: ast.ModuleExpression
public final class ModuleExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public Token endToken = new Token(0, "", 0);
    public Identifier name;
    public BlockStatement body;

    // go: ast.ModuleExpression.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.ModuleExpression.expressionNode");
    }

    // go: ast.ModuleExpression.Pos
    public int pos() {
        throw new Error("TODO: ast.ModuleExpression.Pos");
    }

    // go: ast.ModuleExpression.End
    public int end() {
        throw new Error("TODO: ast.ModuleExpression.End");
    }

    // go: ast.ModuleExpression.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.ModuleExpression.TokenLiteral");
    }

    // go: ast.ModuleExpression.String
    public String string() {
        throw new Error("TODO: ast.ModuleExpression.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
