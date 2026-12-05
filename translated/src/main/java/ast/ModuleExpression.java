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
    }

    // go: ast.ModuleExpression.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.ModuleExpression.End
    public int end() {
        return endToken.pos();
    }

    // go: ast.ModuleExpression.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.ModuleExpression.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append(tokenLiteral());
        out.append(" ");
        out.append(name.string());
        out.append("\n");
        out.append(body.string());
        out.append("\n");
        out.append("end");
        return out.toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
