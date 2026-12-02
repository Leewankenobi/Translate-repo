package ast;

import token.Token;
import java.util.List;

// go: ast.RescueBlock
public final class RescueBlock implements Expression {
    public Token token = new Token(0, "", 0);
    public List<Identifier> exceptionClasses;
    public Identifier exception;
    public BlockStatement body;

    // go: ast.RescueBlock.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.RescueBlock.expressionNode");
    }

    // go: ast.RescueBlock.Pos
    public int pos() {
        throw new Error("TODO: ast.RescueBlock.Pos");
    }

    // go: ast.RescueBlock.End
    public int end() {
        throw new Error("TODO: ast.RescueBlock.End");
    }

    // go: ast.RescueBlock.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.RescueBlock.TokenLiteral");
    }

    // go: ast.RescueBlock.String
    public String string() {
        throw new Error("TODO: ast.RescueBlock.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
