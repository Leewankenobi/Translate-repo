package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;
import java.util.ArrayList;
import java.util.List;

// go: ast.FunctionLiteral
public final class FunctionLiteral implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Token endToken = new Token(Type.ILLEGAL, "", 0);
    public Identifier receiver;
    public Identifier name;
    public List<FunctionParameter> parameters = new ArrayList<>();
    public BlockCapture capturedBlock;
    public BlockStatement body;
    public List<RescueBlock> rescues = new ArrayList<>();

    // go: ast.FunctionLiteral.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.FunctionLiteral.literalNode
    @Override
    public void literalNode() {
    }

    // go: ast.FunctionLiteral.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.FunctionLiteral.End
    @Override
    public int end() {
        return endToken.pos();
    }

    // go: ast.FunctionLiteral.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.FunctionLiteral.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        List<String> params = new ArrayList<>();
        for (FunctionParameter p : parameters) {
            params.add(p.toString());
        }
        if (capturedBlock != null) {
            params.add(capturedBlock.toString());
        }
        out.append("def ");
        if (receiver != null) {
            out.append(receiver.toString());
            out.append(".");
        }
        out.append(name.toString());
        out.append("(");
        out.append(String.join(", ", params));
        out.append(") ");
        if (body != null) {
            out.append(body.toString());
        }
        for (RescueBlock r : rescues) {
            out.append(r.toString());
        }
        out.append(" end");
        return out.toString();
    }
}
