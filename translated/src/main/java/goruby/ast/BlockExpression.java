package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;
import java.util.ArrayList;
import java.util.List;

// go: ast.BlockExpression
public final class BlockExpression implements Expression {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Token endToken = new Token(Type.ILLEGAL, "", 0);
    public List<FunctionParameter> parameters = new ArrayList<>();
    public BlockStatement body;

    // go: ast.BlockExpression.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.BlockExpression.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.BlockExpression.End
    @Override
    public int end() {
        return endToken.pos();
    }

    // go: ast.BlockExpression.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.BlockExpression.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(token.literal());
        if (!parameters.isEmpty()) {
            List<String> args = new ArrayList<>();
            for (FunctionParameter a : parameters) {
                args.add(a.toString());
            }
            out.append("|");
            out.append(String.join(", ", args));
            out.append("|");
            out.append("\n");
        }
        out.append(body.toString());
        out.append("\n");
        if (token.type() == Type.LBRACE) {
            out.append("}");
        } else {
            out.append("end");
        }
        return out.toString();
    }
}
