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
        throw new Error("TODO: ast.ExceptionHandlingBlock.expressionNode");
    }

    // go: ast.ExceptionHandlingBlock.Pos
    public int pos() {
        throw new Error("TODO: ast.ExceptionHandlingBlock.Pos");
    }

    // go: ast.ExceptionHandlingBlock.End
    public int end() {
        throw new Error("TODO: ast.ExceptionHandlingBlock.End");
    }

    // go: ast.ExceptionHandlingBlock.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.ExceptionHandlingBlock.TokenLiteral");
    }

    // go: ast.ExceptionHandlingBlock.String
    public String string() {
        throw new Error("TODO: ast.ExceptionHandlingBlock.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
