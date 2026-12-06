package goruby.ast;

import java.util.ArrayList;
import java.util.stream.Collectors;

// go: ast.ExpressionList
public final class ExpressionList extends ArrayList<Expression> implements Expression, Literal {
    // go: ast.ExpressionList.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.ExpressionList.literalNode
    @Override
    public void literalNode() {
    }

    // go: ast.ExpressionList.Pos
    // Returns End() of the first element, as the Go code does.
    @Override
    public int pos() {
        if (isEmpty()) {
            return 0;
        }
        return get(0).end();
    }

    // go: ast.ExpressionList.End
    @Override
    public int end() {
        if (isEmpty()) {
            return 0;
        }
        return get(size() - 1).end();
    }

    // go: ast.ExpressionList.TokenLiteral
    @Override
    public String tokenLiteral() {
        if (isEmpty()) {
            return "";
        }
        return get(0).tokenLiteral();
    }

    // go: ast.ExpressionList.String
    @Override
    public String toString() {
        return stream().map(Expression::toString).collect(Collectors.joining(", "));
    }
}
