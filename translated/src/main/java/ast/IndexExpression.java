package ast;

import token.Token;

// go: ast.IndexExpression
public final class IndexExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public Expression left;
    public Expression index;
    public Expression length;

    // go: ast.IndexExpression.expressionNode
    public void expressionNode() {
    }

    // go: ast.IndexExpression.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.IndexExpression.End
    public int end() {
        return index.end();
    }

    // go: ast.IndexExpression.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.IndexExpression.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append("(");
        out.append(left.string());
        out.append("[");
        out.append(index.string());
        if (length != null) {
            out.append(", ");
            // Same as the Go source: it writes Index again here, not Length.
            out.append(index.string());
        }
        out.append("])");
        return out.toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
