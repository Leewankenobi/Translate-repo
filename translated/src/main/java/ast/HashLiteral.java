package ast;

import token.Token;
import java.util.Map;

// go: ast.HashLiteral
public final class HashLiteral implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Token rbrace = new Token(0, "", 0);
    public Map<Expression, Expression> map;

    // go: ast.HashLiteral.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.HashLiteral.expressionNode");
    }

    // go: ast.HashLiteral.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.HashLiteral.literalNode");
    }

    // go: ast.HashLiteral.Pos
    public int pos() {
        throw new Error("TODO: ast.HashLiteral.Pos");
    }

    // go: ast.HashLiteral.End
    public int end() {
        throw new Error("TODO: ast.HashLiteral.End");
    }

    // go: ast.HashLiteral.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.HashLiteral.TokenLiteral");
    }

    // go: ast.HashLiteral.String
    public String string() {
        throw new Error("TODO: ast.HashLiteral.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
