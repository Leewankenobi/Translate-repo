package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.ClassExpression
public final class ClassExpression implements Expression {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Token endToken = new Token(Type.ILLEGAL, "", 0);
    public Identifier name;
    public Identifier superClass;
    public BlockStatement body;

    // go: ast.ClassExpression.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.ClassExpression.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.ClassExpression.End
    @Override
    public int end() {
        return endToken.pos();
    }

    // go: ast.ClassExpression.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.ClassExpression.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(tokenLiteral());
        out.append(" ");
        out.append(name.toString());
        if (superClass != null) {
            out.append(" ");
            out.append("<");
            out.append(" ");
            out.append(superClass.toString());
        }
        out.append("\n");
        out.append(body.toString());
        out.append("\n");
        out.append(" end");
        return out.toString();
    }
}
