package ast;

import token.Token;
import java.util.ArrayList;
import java.util.List;

// go: ast.ContextCallExpression
public final class ContextCallExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public Expression context;
    public Identifier function;
    public List<Expression> arguments;
    public BlockExpression block;

    // go: ast.ContextCallExpression.expressionNode
    public void expressionNode() {
    }

    // go: ast.ContextCallExpression.Pos
    public int pos() {
        if (context != null) {
            return context.pos();
        }
        return function.pos();
    }

    // go: ast.ContextCallExpression.End
    public int end() {
        if (block != null) {
            return block.end();
        }
        if (arguments == null || arguments.isEmpty()) {
            return function.end();
        }
        return arguments.get(arguments.size() - 1).end();
    }

    // go: ast.ContextCallExpression.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.ContextCallExpression.String
    public String string() {
        StringBuilder out = new StringBuilder();
        if (context != null) {
            out.append(context.string());
            out.append(".");
        }
        List<String> args = new ArrayList<>();
        if (arguments != null) {
            for (Expression a : arguments) {
                args.add(a.string());
            }
        }
        out.append(function.string());
        out.append("(");
        out.append(String.join(", ", args));
        out.append(")");
        if (block != null) {
            out.append("\n");
            out.append(block.string());
        }
        return out.toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
