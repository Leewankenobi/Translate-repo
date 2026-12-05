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
    }

    // go: ast.ClassExpression.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.ClassExpression.End
    public int end() {
        return endToken.pos();
    }

    // go: ast.ClassExpression.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.ClassExpression.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append(tokenLiteral());
        out.append(" ");
        out.append(name.string());
        if (superClass != null) {
            out.append(" ");
            out.append("<");
            out.append(" ");
            out.append(superClass.string());
        }
        out.append("\n");
        out.append(body.string());
        out.append("\n");
        out.append(" end");
        return out.toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
