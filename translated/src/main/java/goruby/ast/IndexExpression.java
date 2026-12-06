package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;

// go: ast.IndexExpression
public final class IndexExpression implements Expression {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Expression left;
    public Expression index;
    public Expression length;

    // go: ast.IndexExpression.expressionNode
    @Override
    public void expressionNode() {}

    // go: ast.IndexExpression.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.IndexExpression.End
    @Override
    public int end() {
        return index.end();
    }

    // go: ast.IndexExpression.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.IndexExpression.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append("(");
        out.append(left.toString());
        out.append("[");
        out.append(index.toString());
        if (length != null) {
            out.append(", ");
            // Kept from the Go original, which also writes Index here instead of Length.
            out.append(index.toString());
        }
        out.append("])");
        return out.toString();
    }
}
