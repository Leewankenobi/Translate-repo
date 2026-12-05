package ast;

import java.util.ArrayList;
import java.util.List;

/** Go named slice type with methods: a list subclass, so it still behaves like the slice and implements the interfaces. */
// go: ast.ExpressionList
public final class ExpressionList extends ArrayList<Expression> implements Expression, literal {
    // go: ast.ExpressionList.expressionNode
    public void expressionNode() {
    }

    // go: ast.ExpressionList.literalNode
    public void literalNode() {
    }

    // go: ast.ExpressionList.Pos
    public int pos() {
        if (isEmpty()) {
            return 0;
        }
        return get(0).end();
    }

    // go: ast.ExpressionList.End
    public int end() {
        if (isEmpty()) {
            return 0;
        }
        return get(size() - 1).end();
    }

    // go: ast.ExpressionList.TokenLiteral
    public String tokenLiteral() {
        if (isEmpty()) {
            return "";
        }
        return get(0).tokenLiteral();
    }

    // go: ast.ExpressionList.String
    public String string() {
        List<String> elements = new ArrayList<>();
        for (Expression e : this) {
            elements.add(e.string());
        }
        return String.join(", ", elements);
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
