package ast;

import java.util.List;

// go: ast.MultiAssignment
public final class MultiAssignment implements Expression, literal {
    public List<Identifier> variables;
    public List<Expression> values;

    // go: ast.MultiAssignment.String
    public String string() {
        throw new Error("TODO: ast.MultiAssignment.String");
    }

    // go: ast.MultiAssignment.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.MultiAssignment.literalNode");
    }

    // go: ast.MultiAssignment.Pos
    public int pos() {
        throw new Error("TODO: ast.MultiAssignment.Pos");
    }

    // go: ast.MultiAssignment.End
    public int end() {
        throw new Error("TODO: ast.MultiAssignment.End");
    }

    // go: ast.MultiAssignment.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.MultiAssignment.expressionNode");
    }

    // go: ast.MultiAssignment.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.MultiAssignment.TokenLiteral");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
