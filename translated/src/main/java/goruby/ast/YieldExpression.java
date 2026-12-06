package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;
import java.util.ArrayList;
import java.util.List;

// go: ast.YieldExpression
public final class YieldExpression implements Expression {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public List<Expression> arguments = new ArrayList<>();

    // go: ast.YieldExpression.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(token.literal());
        if (!arguments.isEmpty()) {
            List<String> args = new ArrayList<>();
            for (Expression a : arguments) {
                args.add(a.toString());
            }
            out.append(" ");
            out.append(String.join(", ", args));
        }
        return out.toString();
    }

    // go: ast.YieldExpression.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.YieldExpression.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.YieldExpression.End
    @Override
    public int end() {
        if (arguments.isEmpty()) {
            return pos() + 5;
        }
        return arguments.get(arguments.size() - 1).end();
    }

    // go: ast.YieldExpression.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }
}
