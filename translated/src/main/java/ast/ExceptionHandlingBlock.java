package ast;

import token.Token;
import java.util.List;

// go: ast.ExceptionHandlingBlock
public final class ExceptionHandlingBlock implements Expression {
    public Token beginToken = new Token(0, "", 0);
    public Token endToken = new Token(0, "", 0);
    public BlockStatement tryBody;
    public List<RescueBlock> rescues;

    // go: ast.ExceptionHandlingBlock.expressionNode
    public void expressionNode() {
    }

    // go: ast.ExceptionHandlingBlock.Pos
    public int pos() {
        return beginToken.pos();
    }

    // go: ast.ExceptionHandlingBlock.End
    public int end() {
        return endToken.pos();
    }

    // go: ast.ExceptionHandlingBlock.TokenLiteral
    public String tokenLiteral() {
        return beginToken.literal();
    }

    // go: ast.ExceptionHandlingBlock.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append(beginToken.literal());
        out.append("\n");
        out.append(tryBody.string());
        out.append("\n");
        if (rescues != null) {
            for (RescueBlock r : rescues) {
                out.append(r.string());
            }
        }
        out.append("end");
        return out.toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
