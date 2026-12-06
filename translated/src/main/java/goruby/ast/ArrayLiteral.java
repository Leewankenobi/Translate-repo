package goruby.ast;

import goruby.token.Token;
import goruby.token.Type;
import java.util.ArrayList;
import java.util.List;

// go: ast.ArrayLiteral
public final class ArrayLiteral implements Expression, Literal {
    public Token token = new Token(Type.ILLEGAL, "", 0);
    public Token rbracket = new Token(Type.ILLEGAL, "", 0);
    public List<Expression> elements = new ArrayList<>();

    // go: ast.ArrayLiteral.expressionNode
    @Override
    public void expressionNode() {}

    // go: ast.ArrayLiteral.literalNode
    @Override
    public void literalNode() {}

    // go: ast.ArrayLiteral.Pos
    @Override
    public int pos() {
        return token.pos();
    }

    // go: ast.ArrayLiteral.End
    @Override
    public int end() {
        return rbracket.pos();
    }

    // go: ast.ArrayLiteral.TokenLiteral
    @Override
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.ArrayLiteral.String
    @Override
    public String toString() {
        List<String> parts = new ArrayList<>();
        for (Expression el : elements) {
            parts.add(el.toString());
        }
        return "[" + String.join(", ", parts) + "]";
    }
}
