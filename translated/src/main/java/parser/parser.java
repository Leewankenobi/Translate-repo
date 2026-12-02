package parser;

import ast.*;
import java.util.List;
import java.util.Map;
import token.Token;
import lexer.Lexer;

/** Pointer struct (mutated through {@code p.init}): mutable class, identity semantics. */
// go: parser.parser
final class parser {
    go.token.File file = null;
    Lexer l = null;
    List<Throwable> errors = null;

    // Tracing/debugging
    int mode = 0; // parsing mode
    boolean trace = false; // == (mode & Trace != 0)
    int indent = 0; // indentation used for tracing output

    int pos = 0;
    String lastLine = "";
    Token curToken = new Token(0, "", 0);
    Token peekToken = new Token(0, "", 0);

    Map<Integer, prefixParseFn> prefixParseFns = null;
    Map<Integer, infixParseFn> infixParseFns = null;

    // go: parser.parser.init
    void init(go.token.FileSet fset, String filename, byte[] src, int mode) {
        throw new Error("TODO: parser.parser.init");
    }

    // go: parser.parser.printTrace
    void printTrace(Object... a) {
        throw new Error("TODO: parser.parser.printTrace");
    }

    // go: parser.parser.registerPrefix
    void registerPrefix(int tokenType, prefixParseFn fn) {
        throw new Error("TODO: parser.parser.registerPrefix");
    }

    // go: parser.parser.registerInfix
    void registerInfix(int tokenType, infixParseFn fn) {
        throw new Error("TODO: parser.parser.registerInfix");
    }

    // go: parser.parser.nextToken
    void nextToken() {
        throw new Error("TODO: parser.parser.nextToken");
    }

    // go: parser.parser.Errors
    public List<Throwable> errors() {
        throw new Error("TODO: parser.parser.Errors");
    }

    // go: parser.parser.peekError
    void peekError(int... t) {
        throw new Error("TODO: parser.parser.peekError");
    }

    // go: parser.parser.expectError
    void expectError(int... t) {
        throw new Error("TODO: parser.parser.expectError");
    }

    // go: parser.parser.noPrefixParseFnError
    void noPrefixParseFnError(int t) {
        throw new Error("TODO: parser.parser.noPrefixParseFnError");
    }

    // go: parser.parser.ParseProgram
    public Program parseProgram() {
        throw new Error("TODO: parser.parser.ParseProgram");
    }

    // go: parser.parser.parseStatement
    Statement parseStatement() {
        throw new Error("TODO: parser.parser.parseStatement");
    }

    // go: parser.parser.parseReturnStatement
    ReturnStatement parseReturnStatement() {
        throw new Error("TODO: parser.parser.parseReturnStatement");
    }

    // go: parser.parser.parseExpressionStatement
    ExpressionStatement parseExpressionStatement() {
        throw new Error("TODO: parser.parser.parseExpressionStatement");
    }

    // go: parser.parser.parseExpression
    Expression parseExpression(int precedence) {
        throw new Error("TODO: parser.parser.parseExpression");
    }

    // go: parser.parser.parseComment
    Statement parseComment() {
        throw new Error("TODO: parser.parser.parseComment");
    }

    // go: parser.parser.parseExceptionHandlingBlock
    Expression parseExceptionHandlingBlock() {
        throw new Error("TODO: parser.parser.parseExceptionHandlingBlock");
    }

    // go: parser.parser.parseRescueBlock
    RescueBlock parseRescueBlock() {
        throw new Error("TODO: parser.parser.parseRescueBlock");
    }

    // go: parser.parser.parseExpressions
    Expression parseExpressions(Expression left) {
        throw new Error("TODO: parser.parser.parseExpressions");
    }

    // go: parser.parser.parseBlockCapture
    Expression parseBlockCapture() {
        throw new Error("TODO: parser.parser.parseBlockCapture");
    }

    // go: parser.parser.parseAssignmentOperator
    Expression parseAssignmentOperator(Expression left) {
        throw new Error("TODO: parser.parser.parseAssignmentOperator");
    }

    // go: parser.parser.parseAssignment
    Expression parseAssignment(Expression left) {
        throw new Error("TODO: parser.parser.parseAssignment");
    }

    // go: parser.parser.parseInstanceVariable
    Expression parseInstanceVariable() {
        throw new Error("TODO: parser.parser.parseInstanceVariable");
    }

    // go: parser.parser.parseNilLiteral
    Expression parseNilLiteral() {
        throw new Error("TODO: parser.parser.parseNilLiteral");
    }

    // go: parser.parser.parseIdentifier
    Expression parseIdentifier() {
        throw new Error("TODO: parser.parser.parseIdentifier");
    }

    // go: parser.parser.parseGlobal
    Expression parseGlobal() {
        throw new Error("TODO: parser.parser.parseGlobal");
    }

    // go: parser.parser.parseScopedIdentifierExpression
    Expression parseScopedIdentifierExpression(Expression outer) {
        throw new Error("TODO: parser.parser.parseScopedIdentifierExpression");
    }

    // go: parser.parser.parseSelf
    Expression parseSelf() {
        throw new Error("TODO: parser.parser.parseSelf");
    }

    // go: parser.parser.parseKeyword__FILE__
    Expression parseKeyword__FILE__() {
        throw new Error("TODO: parser.parser.parseKeyword__FILE__");
    }

    // go: parser.parser.parseYield
    Expression parseYield() {
        throw new Error("TODO: parser.parser.parseYield");
    }

    // go: parser.parser.parseIntegerLiteral
    Expression parseIntegerLiteral() {
        throw new Error("TODO: parser.parser.parseIntegerLiteral");
    }

    // go: parser.parser.parseStringLiteral
    Expression parseStringLiteral() {
        throw new Error("TODO: parser.parser.parseStringLiteral");
    }

    // go: parser.parser.parseSymbolLiteral
    Expression parseSymbolLiteral() {
        throw new Error("TODO: parser.parser.parseSymbolLiteral");
    }

    // go: parser.parser.parseArrayLiteral
    Expression parseArrayLiteral() {
        throw new Error("TODO: parser.parser.parseArrayLiteral");
    }

    // go: parser.parser.parseBoolean
    Expression parseBoolean() {
        throw new Error("TODO: parser.parser.parseBoolean");
    }

    // go: parser.parser.parseHash
    Expression parseHash() {
        throw new Error("TODO: parser.parser.parseHash");
    }

    // go: parser.parser.parseKeyValue
    java.util.Optional<java.util.Map.Entry<Expression, Expression>> parseKeyValue() {
        throw new Error("TODO: parser.parser.parseKeyValue");
    }

    // go: parser.parser.parseBlock
    Expression parseBlock() {
        throw new Error("TODO: parser.parser.parseBlock");
    }

    // go: parser.parser.parsePrefixExpression
    Expression parsePrefixExpression() {
        throw new Error("TODO: parser.parser.parsePrefixExpression");
    }

    // go: parser.parser.parseInfixExpression
    Expression parseInfixExpression(Expression left) {
        throw new Error("TODO: parser.parser.parseInfixExpression");
    }

    // go: parser.parser.parseIndexExpression
    Expression parseIndexExpression(Expression left) {
        throw new Error("TODO: parser.parser.parseIndexExpression");
    }

    // go: parser.parser.parseGroupedExpression
    Expression parseGroupedExpression() {
        throw new Error("TODO: parser.parser.parseGroupedExpression");
    }

    // go: parser.parser.parseIfExpression
    Expression parseIfExpression() {
        throw new Error("TODO: parser.parser.parseIfExpression");
    }

    // go: parser.parser.parseTenaryIfExpression
    Expression parseTenaryIfExpression(Expression condition) {
        throw new Error("TODO: parser.parser.parseTenaryIfExpression");
    }

    // go: parser.parser.parseModifierConditionalExpression
    Expression parseModifierConditionalExpression(Expression left) {
        throw new Error("TODO: parser.parser.parseModifierConditionalExpression");
    }

    // go: parser.parser.parseLoopExpression
    Expression parseLoopExpression() {
        throw new Error("TODO: parser.parser.parseLoopExpression");
    }

    // go: parser.parser.parseModule
    Expression parseModule() {
        throw new Error("TODO: parser.parser.parseModule");
    }

    // go: parser.parser.parseClass
    Expression parseClass() {
        throw new Error("TODO: parser.parser.parseClass");
    }

    // go: parser.parser.parseFunctionLiteral
    Expression parseFunctionLiteral() {
        throw new Error("TODO: parser.parser.parseFunctionLiteral");
    }

    // go: parser.parser.parseParameters
    List<FunctionParameter> parseParameters(int startToken, int endToken) {
        throw new Error("TODO: parser.parser.parseParameters");
    }

    // go: parser.parser.parseBlockStatement
    BlockStatement parseBlockStatement(int... t) {
        throw new Error("TODO: parser.parser.parseBlockStatement");
    }

    // go: parser.parser.parseMethodCall
    Expression parseMethodCall(Expression context) {
        throw new Error("TODO: parser.parser.parseMethodCall");
    }

    // go: parser.parser.parseContextCallExpression
    Expression parseContextCallExpression(Expression context) {
        throw new Error("TODO: parser.parser.parseContextCallExpression");
    }

    // go: parser.parser.parseCallArgument
    Expression parseCallArgument(Expression function) {
        throw new Error("TODO: parser.parser.parseCallArgument");
    }

    // go: parser.parser.parseCallBlock
    Expression parseCallBlock(Expression function) {
        throw new Error("TODO: parser.parser.parseCallBlock");
    }

    // go: parser.parser.parseCallExpressionWithParens
    Expression parseCallExpressionWithParens(Expression function) {
        throw new Error("TODO: parser.parser.parseCallExpressionWithParens");
    }

    // go: parser.parser.parseCallArguments
    List<Expression> parseCallArguments(int... end) {
        throw new Error("TODO: parser.parser.parseCallArguments");
    }

    // go: parser.parser.parseExpressionList
    List<Expression> parseExpressionList(int... end) {
        throw new Error("TODO: parser.parser.parseExpressionList");
    }

    // go: parser.parser.peekPrecedence
    int peekPrecedence() {
        throw new Error("TODO: parser.parser.peekPrecedence");
    }

    // go: parser.parser.curPrecedence
    int curPrecedence() {
        throw new Error("TODO: parser.parser.curPrecedence");
    }

    // go: parser.parser.currentTokenOneOf
    boolean currentTokenOneOf(int... types) {
        throw new Error("TODO: parser.parser.currentTokenOneOf");
    }

    // go: parser.parser.currentTokenIs
    boolean currentTokenIs(int t) {
        throw new Error("TODO: parser.parser.currentTokenIs");
    }

    // go: parser.parser.peekTokenOneOf
    boolean peekTokenOneOf(int... types) {
        throw new Error("TODO: parser.parser.peekTokenOneOf");
    }

    // go: parser.parser.peekTokenIs
    boolean peekTokenIs(int t) {
        throw new Error("TODO: parser.parser.peekTokenIs");
    }

    // go: parser.parser.accept
    boolean accept(int t) {
        throw new Error("TODO: parser.parser.accept");
    }

    // go: parser.parser.acceptOneOf
    boolean acceptOneOf(int... t) {
        throw new Error("TODO: parser.parser.acceptOneOf");
    }

    // go: parser.parser.consume
    boolean consume(int t) {
        throw new Error("TODO: parser.parser.consume");
    }

}
