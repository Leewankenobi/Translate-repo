package ast;

import token.Token;
import java.util.List;

// go: ast.ArrayLiteral
public final class ArrayLiteral implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Token rbracket = new Token(0, "", 0);
    public List<Expression> elements;

    // go: ast.ArrayLiteral.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.ArrayLiteral.expressionNode");
    }

    // go: ast.ArrayLiteral.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.ArrayLiteral.literalNode");
    }

    // go: ast.ArrayLiteral.Pos
    public int pos() {
        throw new Error("TODO: ast.ArrayLiteral.Pos");
    }

    // go: ast.ArrayLiteral.End
    public int end() {
        throw new Error("TODO: ast.ArrayLiteral.End");
    }

    // go: ast.ArrayLiteral.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.ArrayLiteral.TokenLiteral");
    }

    // go: ast.ArrayLiteral.String
    public String string() {
        throw new Error("TODO: ast.ArrayLiteral.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
