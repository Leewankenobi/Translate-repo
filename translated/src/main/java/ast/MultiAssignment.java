package ast;

import java.util.ArrayList;
import java.util.List;

// go: ast.MultiAssignment
public final class MultiAssignment implements Expression, literal {
    public List<Identifier> variables;
    public List<Expression> values;

    // go: ast.MultiAssignment.String
    public String string() {
        List<String> vars = new ArrayList<>(variables.size());
        for (Identifier v : variables) {
            vars.add(v.value);
        }
        List<String> valueStrings = new ArrayList<>(values.size());
        for (Expression v : values) {
            valueStrings.add(v.string());
        }
        return String.join(", ", vars) + " = " + String.join(", ", valueStrings);
    }

    // go: ast.MultiAssignment.literalNode
    public void literalNode() {
    }

    // go: ast.MultiAssignment.Pos
    public int pos() {
        return variables.get(0).pos();
    }

    // go: ast.MultiAssignment.End
    public int end() {
        return values.get(values.size() - 1).end();
    }

    // go: ast.MultiAssignment.expressionNode
    public void expressionNode() {
    }

    // go: ast.MultiAssignment.TokenLiteral
    public String tokenLiteral() {
        return variables.get(0).token.literal();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
