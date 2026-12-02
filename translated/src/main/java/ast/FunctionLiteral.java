package ast;

import token.Token;
import java.util.List;

// go: ast.FunctionLiteral
public final class FunctionLiteral implements Expression, literal {
    public Token token = new Token(0, "", 0);
    public Token endToken = new Token(0, "", 0);
    public Identifier receiver;
    public Identifier name;
    public List<FunctionParameter> parameters;
    public BlockCapture capturedBlock;
    public BlockStatement body;
    public List<RescueBlock> rescues;

    // go: ast.FunctionLiteral.expressionNode
    public void expressionNode() {
        throw new Error("TODO: ast.FunctionLiteral.expressionNode");
    }

    // go: ast.FunctionLiteral.literalNode
    public void literalNode() {
        throw new Error("TODO: ast.FunctionLiteral.literalNode");
    }

    // go: ast.FunctionLiteral.Pos
    public int pos() {
        throw new Error("TODO: ast.FunctionLiteral.Pos");
    }

    // go: ast.FunctionLiteral.End
    public int end() {
        throw new Error("TODO: ast.FunctionLiteral.End");
    }

    // go: ast.FunctionLiteral.TokenLiteral
    public String tokenLiteral() {
        throw new Error("TODO: ast.FunctionLiteral.TokenLiteral");
    }

    // go: ast.FunctionLiteral.String
    public String string() {
        throw new Error("TODO: ast.FunctionLiteral.String");
    }

    /** Go prints nodes through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
