package ast;

// go: ast.FunctionParameter
public final class FunctionParameter implements Expression {
    public Identifier name;
    public Expression default_;

    // go: ast.FunctionParameter.expressionNode
    public void expressionNode() {
    }

    // go: ast.FunctionParameter.Pos
    public int pos() {
        return name.pos();
    }

    // go: ast.FunctionParameter.End
    public int end() {
        if (default_ != null) {
            return default_.end();
        }
        return name.end();
    }

    // go: ast.FunctionParameter.TokenLiteral
    public String tokenLiteral() {
        return name.tokenLiteral();
    }

    // go: ast.FunctionParameter.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append(name.string());
        if (default_ != null) {
            out.append(" = ");
            out.append(AstPackage.encloseInParensIfNeeded(default_));
        }
        return out.toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
