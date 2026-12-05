package ast;

import token.Token;
import java.util.ArrayList;
import java.util.List;

// go: ast.YieldExpression
public final class YieldExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public List<Expression> arguments;

    // go: ast.YieldExpression.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append(token.literal());
        if (arguments != null && !arguments.isEmpty()) {
            List<String> args = new ArrayList<>();
            for (Expression a : arguments) {
                args.add(a.string());
            }
            out.append(" ");
            out.append(String.join(", ", args));
        }
        return out.toString();
    }

    // go: ast.YieldExpression.expressionNode
    public void expressionNode() {
    }

    // go: ast.YieldExpression.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.YieldExpression.End
    public int end() {
        if (arguments == null || arguments.isEmpty()) {
            return pos() + 5;
        }
        return arguments.get(arguments.size() - 1).end();
    }

    // go: ast.YieldExpression.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
