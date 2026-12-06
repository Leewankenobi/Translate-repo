package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.Assignment
public final class Assignment implements Expression {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Expression left;
    public Expression right;

    // go: ast.Assignment.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(Asts.encloseInParensIfNeeded(left));
        out.append(" = ");
        out.append(Asts.encloseInParensIfNeeded(right));
        return out.toString();
    }

    // go: ast.Assignment.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.Assignment.Pos
    @Override
    public int pos() {
        return left.pos();
    }

    // go: ast.Assignment.End
    @Override
    public int end() {
        return right.end();
    }

    // go: ast.Assignment.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }
}
