package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.ModuleExpression
public final class ModuleExpression implements Expression {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Token endToken = new Token(Type.ILLEGAL, "", 0);
    public Identifier name;
    public BlockStatement body;

    // go: ast.ModuleExpression.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.ModuleExpression.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.ModuleExpression.End
    @Override
    public int end() {
        return endToken.pos();
    }

    // go: ast.ModuleExpression.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.ModuleExpression.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(tokenLiteral());
        out.append(" ");
        out.append(name.toString());
        out.append("\n");
        out.append(body.toString());
        out.append("\n");
        out.append("end");
        return out.toString();
    }
}
