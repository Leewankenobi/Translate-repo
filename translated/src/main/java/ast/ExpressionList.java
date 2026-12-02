package ast;

import java.util.ArrayList;

/** Go named slice type with methods: a list subclass, so it still behaves like the slice and implements the interfaces. */
// go: ast.ExpressionList
public final class ExpressionList extends ArrayList<Expression> implements Expression, literal {
    // go: ast.ExpressionList.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.ExpressionList.expressionNode");
    }

    // go: ast.ExpressionList.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.ExpressionList.literalNode");
    }

    // go: ast.ExpressionList.Pos
    public int pos() {
        throw new Error("TODO: ast.ExpressionList.Pos");
    }

    // go: ast.ExpressionList.End
    public int end() {
        throw new Error("TODO: ast.ExpressionList.End");
    }

    // go: ast.ExpressionList.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.ExpressionList.TokenLiteral");
    }

    // go: ast.ExpressionList.String
    public String string() {
        throw new Error("TODO: ast.ExpressionList.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
