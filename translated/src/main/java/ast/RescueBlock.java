package ast;

import token.Token;
import java.util.ArrayList;
import java.util.List;

// go: ast.RescueBlock
public final class RescueBlock implements Expression {
    public Token token = new Token(0, "", 0);
    public List<Identifier> exceptionClasses;
    public Identifier exception;
    public BlockStatement body;

    // go: ast.RescueBlock.expressionNode
    public void expressionNode() {
    }

    // go: ast.RescueBlock.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.RescueBlock.End
    public int end() {
        return body.end();
    }

    // go: ast.RescueBlock.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.RescueBlock.String
    public String string() {
        StringBuilder out = new StringBuilder();
        out.append(token.literal());
        if (exceptionClasses != null && !exceptionClasses.isEmpty()) {
            List<String> classes = new ArrayList<>();
            for (Identifier c : exceptionClasses) {
                classes.add(c.string());
            }
            out.append(String.join(", ", classes));
        }
        if (exception != null) {
            out.append(" => ");
            out.append(exception.string());
        }
        out.append("\n");
        out.append(body.string());
        out.append("\n");
        return out.toString();
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
