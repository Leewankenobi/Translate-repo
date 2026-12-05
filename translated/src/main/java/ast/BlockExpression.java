package ast;

import token.Token;
import token.TokenPackage;
import java.util.ArrayList;
import java.util.List;

// go: ast.BlockExpression
public final class BlockExpression implements Expression {
    public Token token = new Token(0, "", 0);
    public Token endToken = new Token(0, "", 0);
    public List<FunctionParameter> parameters;
    public BlockStatement body;

    // go: ast.BlockExpression.expressionNode
    public void expressionNode() {
    }

    // go: ast.BlockExpression.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.BlockExpression.End
    public int end() {
        return endToken.pos();
    }

    // go: ast.BlockExpression.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.BlockExpression.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append(token.literal());
        if (parameters != null && !parameters.isEmpty()) {
            List<String> args = new ArrayList<>();
            for (FunctionParameter a : parameters) {
                args.add(a.string());
            }
            out.append("|");
            out.append(String.join(", ", args));
            out.append("|");
            out.append("\n");
        }
        out.append(body.string());
        out.append("\n");
        if (token.type() == TokenPackage.LBRACE) {
            out.append("}");
        } else {
            out.append("end");
        }
        return out.toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
