package ast;

import token.Token;
import java.util.ArrayList;
import java.util.List;

// go: ast.FunctionLiteral
public final class FunctionLiteral implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Token endToken = new Token(0, "", 0);
    public Identifier receiver;
    public Identifier name;
    public List<FunctionParameter> parameters;
    public BlockCapture capturedBlock;
    public BlockStatement body;
    public List<RescueBlock> rescues;

    // go: ast.FunctionLiteral.expressionNode
    public void expressionNode() {
    }

    // go: ast.FunctionLiteral.literalNode
    public void literalNode() {
    }

    // go: ast.FunctionLiteral.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.FunctionLiteral.End
    public int end() {
        return endToken.pos();
    }

    // go: ast.FunctionLiteral.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.FunctionLiteral.String
    public String string() {
        StringBuilder out = new StringBuilder();
        List<String> params = new ArrayList<>();
        if (parameters != null) {
            for (FunctionParameter p : parameters) {
                params.add(p.string());
            }
        }
        if (capturedBlock != null) {
            params.add(capturedBlock.string());
        }
        out.append("def ");
        if (receiver != null) {
            out.append(receiver.string());
            out.append(".");
        }
        out.append(name.string());
        out.append("(");
        out.append(String.join(", ", params));
        out.append(") ");
        if (body != null) {
            out.append(body.string());
        }
        if (rescues != null) {
            for (RescueBlock r : rescues) {
                out.append(r.string());
            }
        }
        out.append(" end");
        return out.toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
