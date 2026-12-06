package goruby.ast;


// go: ast.FunctionParameter
public final class FunctionParameter implements Expression {
    public Identifier name;
    public Expression default_;

    // go: ast.FunctionParameter.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.FunctionParameter.Pos
    @Override
    public int pos() {
        return name.pos();
    }

    // go: ast.FunctionParameter.End
    @Override
    public int end() {
        if (default_ != null) {
            return default_.end();
        }
        return name.end();
    }

    // go: ast.FunctionParameter.TokenLiteral
    @Override
    public String tokenLiteral() {
        return name.tokenLiteral();
    }

    // go: ast.FunctionParameter.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(name.toString());
        if (default_ != null) {
            out.append(" = ");
            out.append(Asts.encloseInParensIfNeeded(default_));
        }
        return out.toString();
    }
}
