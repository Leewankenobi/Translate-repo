package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;
import java.util.ArrayList;
import java.util.List;

// go: ast.ExceptionHandlingBlock
public final class ExceptionHandlingBlock implements Expression {
    public Token beginToken = new Token(Type.ILLEGAL, "", 0);
    public Token endToken = new Token(Type.ILLEGAL, "", 0);
    public BlockStatement tryBody;
    public List<RescueBlock> rescues = new ArrayList<>();

    // go: ast.ExceptionHandlingBlock.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.ExceptionHandlingBlock.Pos
    @Override
    public int pos() {
        return beginToken.pos();
    }

    // go: ast.ExceptionHandlingBlock.End
    @Override
    public int end() {
        return endToken.pos();
    }

    // go: ast.ExceptionHandlingBlock.TokenLiteral
    @Override
    public String tokenLiteral() {
        return beginToken.literal();
    }

    // go: ast.ExceptionHandlingBlock.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(beginToken.literal());
        out.append("\n");
        out.append(tryBody.toString());
        out.append("\n");
        for (RescueBlock r : rescues) {
            out.append(r.toString());
        }
        out.append("end");
        return out.toString();
    }
}
