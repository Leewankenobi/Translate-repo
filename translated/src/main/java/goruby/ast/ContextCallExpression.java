package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;
import java.util.ArrayList;
import java.util.List;

// go: ast.ContextCallExpression
public final class ContextCallExpression implements Expression {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Expression context;
    public Identifier function;
    public List<Expression> arguments = new ArrayList<>();
    public BlockExpression block;

    // go: ast.ContextCallExpression.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.ContextCallExpression.Pos
    @Override
    public int pos() {
        if (context != null) {
            return context.pos();
        }
        return function.pos();
    }

    // go: ast.ContextCallExpression.End
    @Override
    public int end() {
        if (block != null) {
            return block.end();
        }
        if (arguments.isEmpty()) {
            return function.end();
        }
        return arguments.get(arguments.size() - 1).end();
    }

    // go: ast.ContextCallExpression.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.ContextCallExpression.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        if (context != null) {
            out.append(context.toString());
            out.append(".");
        }
        List<String> args = new ArrayList<>();
        for (Expression a : arguments) {
            args.add(a.toString());
        }
        out.append(function.toString());
        out.append("(");
        out.append(String.join(", ", args));
        out.append(")");
        if (block != null) {
            out.append("\n");
            out.append(block.toString());
        }
        return out.toString();
    }
}
