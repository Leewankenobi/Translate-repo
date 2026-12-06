package goruby.ast;

import java.util.ArrayList;
import java.util.List;

// go: ast.MultiAssignment
public final class MultiAssignment implements Expression, Literal {
    public List<Identifier> variables = new ArrayList<>();
    public List<Expression> values = new ArrayList<>();

    // go: ast.MultiAssignment.String
    @Override
    public String toString() {
        List<String> vars = new ArrayList<>(variables.size());
        for (Identifier v : variables) {
            vars.add(v.value);
        }
        List<String> vals = new ArrayList<>(values.size());
        for (Expression v : values) {
            vals.add(v.toString());
        }
        return String.join(", ", vars) + " = " + String.join(", ", vals);
    }

    // go: ast.MultiAssignment.literalNode
    @Override
    public void literalNode() {
    }

    // go: ast.MultiAssignment.Pos
    @Override
    public int pos() {
        return variables.get(0).pos();
    }

    // go: ast.MultiAssignment.End
    @Override
    public int end() {
        return values.get(values.size() - 1).end();
    }

    // go: ast.MultiAssignment.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.MultiAssignment.TokenLiteral
    @Override
    public String tokenLiteral() {
        return variables.get(0).token.literal();
    }
}
