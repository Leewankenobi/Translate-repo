package ast;

// go: ast.FunctionParameter
public final class FunctionParameter implements Expression {
    public Identifier name;
    public Expression default_;

    // go: ast.FunctionParameter.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.FunctionParameter.expressionNode");
    }

    // go: ast.FunctionParameter.Pos
    public int pos() {
        throw new Error("TODO: ast.FunctionParameter.Pos");
    }

    // go: ast.FunctionParameter.End
    public int end() {
        throw new Error("TODO: ast.FunctionParameter.End");
    }

    // go: ast.FunctionParameter.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.FunctionParameter.TokenLiteral");
    }

    // go: ast.FunctionParameter.String
    public String string() {
        throw new Error("TODO: ast.FunctionParameter.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
