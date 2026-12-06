package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

// go: ast.RescueBlock
public final class RescueBlock implements Expression {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public List<Identifier> exceptionClasses = new ArrayList<>();
    public Identifier exception;
    public BlockStatement body;

    // go: ast.RescueBlock.expressionNode
    @Override
    public void expressionNode() {
    }

    // go: ast.RescueBlock.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.RescueBlock.End
    @Override
    public int end() {
        return body.end();
    }

    // go: ast.RescueBlock.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.RescueBlock.String
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        out.append(token.literal());
        if (!exceptionClasses.isEmpty()) {
            out.append(exceptionClasses.stream().map(Identifier::toString).collect(Collectors.joining(", ")));
        }
        if (exception != null) {
            out.append(" => ");
            out.append(exception.toString());
        }
        out.append("\n");
        out.append(body.toString());
        out.append("\n");
        return out.toString();
    }
}
