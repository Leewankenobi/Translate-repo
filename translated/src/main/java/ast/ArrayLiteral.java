package ast;

import token.Token;
import java.util.ArrayList;
import java.util.List;

// go: ast.ArrayLiteral
public final class ArrayLiteral implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Token rbracket = new Token(0, "", 0);
    public List<Expression> elements;

    // go: ast.ArrayLiteral.expressionNode
    public void expressionNode() {
    }

    // go: ast.ArrayLiteral.literalNode
    public void literalNode() {
    }

    // go: ast.ArrayLiteral.Pos
    public int pos() {
        return token.pos();
    }

    // go: ast.ArrayLiteral.End
    public int end() {
        return rbracket.pos();
    }

    // go: ast.ArrayLiteral.TokenLiteral
    public String tokenLiteral() {
        return token.literal();
    }

    // go: ast.ArrayLiteral.String
    public String string() {
        List<String> parts = new ArrayList<>();
        if (elements != null) {
            for (Expression el : elements) {
                parts.add(el.string());
            }
        }
        return "[" + String.join(", ", parts) + "]";
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
