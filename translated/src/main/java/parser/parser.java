package parser;

import ast.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import token.Token;
import token.TokenPackage;
import lexer.Lexer;
import lexer.LexerPackage;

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
        this.file = fset.addFile(filename, -1, src.length);

        this.l = LexerPackage.new_(new String(src, java.nio.charset.StandardCharsets.UTF_8));
        this.errors = new ArrayList<>();

        this.mode = mode;
        this.trace = (mode & ParserPackage.TRACE) != 0; // for convenience (p.trace is used frequently)

        this.prefixParseFns = new HashMap<>();
        registerPrefix(TokenPackage.IDENT, this::parseIdentifier);
        registerPrefix(TokenPackage.CONST, this::parseIdentifier);
        registerPrefix(TokenPackage.AT, this::parseInstanceVariable);
        registerPrefix(TokenPackage.INT, this::parseIntegerLiteral);
        registerPrefix(TokenPackage.STRING, this::parseStringLiteral);
        registerPrefix(TokenPackage.BANG, this::parsePrefixExpression);
        registerPrefix(TokenPackage.MINUS, this::parsePrefixExpression);
        registerPrefix(TokenPackage.TRUE, this::parseBoolean);
        registerPrefix(TokenPackage.FALSE, this::parseBoolean);
        registerPrefix(TokenPackage.LPAREN, this::parseGroupedExpression);
        registerPrefix(TokenPackage.IF, this::parseIfExpression);
        registerPrefix(TokenPackage.UNLESS, this::parseIfExpression);
        registerPrefix(TokenPackage.WHILE, this::parseLoopExpression);
        registerPrefix(TokenPackage.DEF, this::parseFunctionLiteral);
        registerPrefix(TokenPackage.SYMBEG, this::parseSymbolLiteral);
        registerPrefix(TokenPackage.LBRACKET, this::parseArrayLiteral);
        registerPrefix(TokenPackage.NIL, this::parseNilLiteral);
        registerPrefix(TokenPackage.SELF, this::parseSelf);
        registerPrefix(TokenPackage.MODULE, this::parseModule);
        registerPrefix(TokenPackage.CLASS, this::parseClass);
        registerPrefix(TokenPackage.LBRACE, this::parseHash);
        registerPrefix(TokenPackage.DO, this::parseBlock);
        registerPrefix(TokenPackage.YIELD, this::parseYield);
        registerPrefix(TokenPackage.GLOBAL, this::parseGlobal);
        registerPrefix(TokenPackage.KEYWORD__FILE__, this::parseKeyword__FILE__);
        registerPrefix(TokenPackage.BEGIN, this::parseExceptionHandlingBlock);
        registerPrefix(TokenPackage.CAPTURE, this::parseBlockCapture);

        this.infixParseFns = new HashMap<>();
        registerInfix(TokenPackage.PLUS, this::parseInfixExpression);
        registerInfix(TokenPackage.MINUS, this::parseInfixExpression);
        registerInfix(TokenPackage.SLASH, this::parseInfixExpression);
        registerInfix(TokenPackage.ASTERISK, this::parseInfixExpression);
        registerInfix(TokenPackage.MODULO, this::parseInfixExpression);
        registerInfix(TokenPackage.AND, this::parseInfixExpression);
        registerInfix(TokenPackage.PIPE, this::parseInfixExpression);
        registerInfix(TokenPackage.EQ, this::parseInfixExpression);
        registerInfix(TokenPackage.NOTEQ, this::parseInfixExpression);
        registerInfix(TokenPackage.LT, this::parseInfixExpression);
        registerInfix(TokenPackage.GT, this::parseInfixExpression);
        registerInfix(TokenPackage.LTE, this::parseInfixExpression);
        registerInfix(TokenPackage.GTE, this::parseInfixExpression);
        registerInfix(TokenPackage.LOGICALOR, this::parseInfixExpression);
        registerInfix(TokenPackage.LOGICALAND, this::parseInfixExpression);
        registerInfix(TokenPackage.SPACESHIP, this::parseInfixExpression);
        registerInfix(TokenPackage.LSHIFT, this::parseInfixExpression);
        registerInfix(TokenPackage.ASSIGN, this::parseAssignment);
        registerInfix(TokenPackage.ADDASSIGN, this::parseAssignmentOperator);
        registerInfix(TokenPackage.SUBASSIGN, this::parseAssignmentOperator);
        registerInfix(TokenPackage.MULASSIGN, this::parseAssignmentOperator);
        registerInfix(TokenPackage.DIVASSIGN, this::parseAssignmentOperator);
        registerInfix(TokenPackage.MODASSIGN, this::parseAssignmentOperator);
        registerInfix(TokenPackage.IF, this::parseModifierConditionalExpression);
        registerInfix(TokenPackage.UNLESS, this::parseModifierConditionalExpression);
        registerInfix(TokenPackage.QMARK, this::parseTenaryIfExpression);
        registerInfix(TokenPackage.LPAREN, this::parseCallExpressionWithParens);
        registerInfix(TokenPackage.IDENT, this::parseCallArgument);
        registerInfix(TokenPackage.CONST, this::parseCallArgument);
        registerInfix(TokenPackage.GLOBAL, this::parseCallArgument);
        registerInfix(TokenPackage.INT, this::parseCallArgument);
        registerInfix(TokenPackage.STRING, this::parseCallArgument);
        registerInfix(TokenPackage.SYMBEG, this::parseCallArgument);
        registerInfix(TokenPackage.CAPTURE, this::parseCallArgument);
        registerInfix(TokenPackage.SELF, this::parseCallArgument);
        registerInfix(TokenPackage.LBRACE, this::parseCallBlock);
        registerInfix(TokenPackage.DO, this::parseCallBlock);
        registerInfix(TokenPackage.DOT, this::parseMethodCall);
        registerInfix(TokenPackage.COMMA, this::parseExpressions);
        registerInfix(TokenPackage.LBRACKET, this::parseIndexExpression);
        registerInfix(TokenPackage.SCOPE, this::parseScopedIdentifierExpression);

        // Read two tokens, so curToken and peekToken are both set
        nextToken();
        nextToken();
    }

    // go: parser.parser.printTrace
    void printTrace(Object... a) {
        final String dots = ". . . . . . . . . . . . . . . . . . . . . . . . . . . . . . . . ";
        final int n = dots.length();
        go.token.Position pos = file.position(this.pos);
        System.out.print(String.format("%5d:%3d: ", pos.line, pos.column));
        int i = 2 * indent;
        while (i > n) {
            System.out.print(dots);
            i -= n;
        }
        // i <= n
        System.out.print(dots.substring(0, i));
        // fmt.Println: operands separated by spaces
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < a.length; k++) {
            if (k > 0) {
                sb.append(' ');
            }
            sb.append(a[k]);
        }
        System.out.println(sb);
    }

    // go: parser.parser.registerPrefix
    void registerPrefix(int tokenType, prefixParseFn fn) {
        prefixParseFns.put(tokenType, fn);
    }

    // go: parser.parser.registerInfix
    void registerInfix(int tokenType, infixParseFn fn) {
        infixParseFns.put(tokenType, fn);
    }

    // go: parser.parser.nextToken
    void nextToken() {
        // Because of one-token look-ahead, print the previous token
        // when tracing as it provides a more readable output. The
        // very first token (!p.pos.IsValid()) is not initialized
        // (it is token.ILLEGAL), so don't print it .
        if (trace && pos > 0) {
            String s = token.Type.string(curToken.type());
            if (curToken.isLiteral()) {
                printTrace(s, curToken.literal());
            } else if (curToken.isOperator() || curToken.isKeyword()) {
                printTrace("\"" + s + "\"");
            } else {
                printTrace(s);
            }
        }
        curToken = peekToken;
        pos = curToken.pos();
        lastLine += curToken.literal();
        if (curToken.type() == TokenPackage.NEWLINE) {
            file.addLine(pos);
            lastLine = "";
        }
        if (l.hasNext()) {
            peekToken = l.nextToken();
        } else {
            peekToken = TokenPackage.newToken(TokenPackage.EOF, "", -1);
        }
    }

    // go: parser.parser.Errors
    public List<Throwable> errors() {
        return errors;
    }

    // go: parser.parser.peekError
    void peekError(int... t) {
        go.token.Position epos = file.position(pos);
        unexpectedTokenError err = new unexpectedTokenError();
        err.pos = epos;
        err.expectedTokens = Arrays.stream(t).boxed().toList();
        err.actualToken = peekToken.type();
        errors.add(new RuntimeException(err)); // errors.WithStack(err)
    }

    // go: parser.parser.expectError
    void expectError(int... t) {
        go.token.Position epos = file.position(pos);
        unexpectedTokenError err = new unexpectedTokenError();
        err.pos = epos;
        err.expectedTokens = Arrays.stream(t).boxed().toList();
        err.actualToken = curToken.type();
        errors.add(new RuntimeException(err)); // errors.WithStack(err)
    }

    // go: parser.parser.noPrefixParseFnError
    void noPrefixParseFnError(int t) {
        String msg = "no prefix parse function for type " + token.Type.string(t) + " found";
        go.token.Position epos = file.position(pos);
        if (!epos.filename.isEmpty() || epos.isValid()) {
            msg = epos.string() + ": " + msg;
        }
        errors.add(new RuntimeException(msg));
    }

    // go: parser.parser.ParseProgram
    public Program parseProgram() {
        Program program = new Program();
        program.file = file;
        program.statements = new ArrayList<>();
        while (!currentTokenIs(TokenPackage.EOF)) {
            if (currentTokenIs(TokenPackage.NEWLINE)) {
                // Early exit
                nextToken();
                continue;
            }
            Statement stmt = parseStatement();
            if (stmt != null) {
                program.statements.add(stmt);
            }
            nextToken();
        }
        if (!errors.isEmpty()) {
            throw ParserPackage.newErrors("Parsing errors", errors.toArray(new Throwable[0]));
        }
        return program;
    }

    // go: parser.parser.parseStatement
    Statement parseStatement() {
        if (trace) {
            ParserPackage.trace(this, "parseStatement");
        }
        try {
            switch (curToken.type()) {
                case TokenPackage.ILLEGAL: {
                    String msg = curToken.literal();
                    go.token.Position epos = file.position(pos);
                    if (!epos.filename.isEmpty() || epos.isValid()) {
                        msg = epos.string() + ": " + msg;
                    }
                    errors.add(new RuntimeException(msg));
                    return null;
                }
                case TokenPackage.EOF:
                    expectError(TokenPackage.NEWLINE);
                    return null;
                case TokenPackage.NEWLINE:
                    return null;
                case TokenPackage.RETURN:
                    return parseReturnStatement();
                case TokenPackage.HASH:
                    return parseComment();
                default:
                    return parseExpressionStatement();
            }
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseReturnStatement
    ReturnStatement parseReturnStatement() {
        if (trace) {
            ParserPackage.trace(this, "parseReturnStatement");
        }
        try {
            ReturnStatement stmt = new ReturnStatement();
            stmt.token = curToken;
            nextToken();

            if (currentTokenOneOf(TokenPackage.NEWLINE, TokenPackage.SEMICOLON)) {
                nextToken();
                return stmt;
            }

            Token valToken = curToken;
            stmt.returnValue = parseExpression(ParserPackage.PREC_LOWEST);
            if (stmt.returnValue instanceof ExpressionList list) {
                ArrayLiteral literal = new ArrayLiteral();
                literal.elements = list;
                stmt.returnValue = literal;
            }

            if (peekTokenOneOf(TokenPackage.NEWLINE, TokenPackage.SEMICOLON)) {
                nextToken();
                return stmt;
            }

            if (!peekTokenIs(TokenPackage.COMMA)) {
                peekError(TokenPackage.COMMA);
                return null;
            }

            ArrayLiteral arr = new ArrayLiteral();
            arr.token = valToken;
            arr.elements = new ArrayList<>();
            arr.elements.add(stmt.returnValue);
            while (peekTokenIs(TokenPackage.COMMA)) {
                consume(TokenPackage.COMMA);
                arr.elements.add(parseExpression(ParserPackage.PREC_LOWEST));
            }
            arr.rbracket = curToken;
            stmt.returnValue = arr;

            if (!acceptOneOf(TokenPackage.NEWLINE, TokenPackage.SEMICOLON)) {
                return null;
            }
            return stmt;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseExpressionStatement
    ExpressionStatement parseExpressionStatement() {
        if (trace) {
            ParserPackage.trace(this, "parseExpressionStatement");
        }
        try {
            ExpressionStatement stmt = new ExpressionStatement();
            stmt.token = curToken;
            stmt.expression = parseExpression(ParserPackage.PREC_LOWEST);
            if (peekTokenOneOf(TokenPackage.SEMICOLON, TokenPackage.NEWLINE)) {
                nextToken();
            }
            return stmt;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseExpression
    Expression parseExpression(int precedence) {
        if (trace) {
            ParserPackage.trace(this, "parseExpression");
        }
        try {
            prefixParseFn prefix = prefixParseFns.get(curToken.type());
            if (prefix == null) {
                noPrefixParseFnError(curToken.type());
                return null;
            }
            Expression leftExp = prefix.invoke();
            while (precedence < peekPrecedence()) {
                if (leftExp == null) {
                    return null; // fail early and stop parsing
                }
                if (currentTokenOneOf(TokenPackage.NEWLINE, TokenPackage.SEMICOLON)) {
                    return leftExp;
                }
                infixParseFn infix = infixParseFns.get(peekToken.type());
                if (infix == null) {
                    return leftExp;
                }
                nextToken();
                leftExp = infix.invoke(leftExp);
            }
            return leftExp;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseComment
    Statement parseComment() {
        if (trace) {
            ParserPackage.trace(this, "parseComment");
        }
        try {
            Comment comment = new Comment();
            comment.token = curToken;
            if (!accept(TokenPackage.STRING)) {
                return null;
            }
            comment.value = curToken.literal();
            if (!peekTokenOneOf(TokenPackage.NEWLINE, TokenPackage.EOF)) {
                go.token.Position epos = file.position(pos);
                errors.add(new RuntimeException(epos.string() + ": Expected newline or eof after comment"));
                return null;
            }

            if ((mode & ParserPackage.PARSE_COMMENTS) == 0) {
                return null;
            }
            return comment;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseExceptionHandlingBlock
    Expression parseExceptionHandlingBlock() {
        if (trace) {
            ParserPackage.trace(this, "parseExceptionHandlingBlock");
        }
        try {
            ExceptionHandlingBlock block = new ExceptionHandlingBlock();
            block.beginToken = curToken;
            if (!accept(TokenPackage.NEWLINE)) {
                return null;
            }
            block.tryBody = parseBlockStatement(TokenPackage.END, TokenPackage.RESCUE);
            block.rescues = new ArrayList<>();
            while (peekTokenIs(TokenPackage.RESCUE)) {
                accept(TokenPackage.RESCUE);
                RescueBlock rescue = parseRescueBlock();
                block.rescues.add(rescue);
            }
            if (!accept(TokenPackage.END)) {
                return null;
            }
            block.endToken = curToken;
            return block;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseRescueBlock
    RescueBlock parseRescueBlock() {
        if (trace) {
            ParserPackage.trace(this, "parseRescueBlock");
        }
        try {
            RescueBlock block = new RescueBlock();
            block.token = curToken;
            List<Identifier> classes = new ArrayList<>();
            while (peekTokenIs(TokenPackage.CONST)) {
                accept(TokenPackage.CONST);
                Identifier class_ = new Identifier();
                class_.token = curToken;
                class_.value = curToken.literal();
                classes.add(class_);
                if (peekTokenIs(TokenPackage.COMMA)) {
                    accept(TokenPackage.COMMA);
                }
            }
            block.exceptionClasses = classes;

            if (peekTokenIs(TokenPackage.HASHROCKET)) {
                accept(TokenPackage.HASHROCKET);
                if (!accept(TokenPackage.IDENT)) {
                    return null;
                }
                Identifier exception = new Identifier();
                exception.token = curToken;
                exception.value = curToken.literal();
                block.exception = exception;
            }
            if (!accept(TokenPackage.NEWLINE)) {
                return null;
            }
            block.body = parseBlockStatement(TokenPackage.END);
            return block;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseExpressions
    Expression parseExpressions(Expression left) {
        if (trace) {
            ParserPackage.trace(this, "parseExpressions");
        }
        try {
            nextToken();
            ExpressionList elements = new ExpressionList();
            elements.add(left);
            Expression next = parseExpression(ParserPackage.PREC_ASSIGNMENT);
            elements.add(next);
            while (peekTokenIs(TokenPackage.COMMA)) {
                consume(TokenPackage.COMMA);
                next = parseExpression(ParserPackage.PREC_ASSIGNMENT);
                elements.add(next);
            }
            return elements;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseBlockCapture
    Expression parseBlockCapture() {
        if (trace) {
            ParserPackage.trace(this, "parseBlockCapture");
        }
        try {
            BlockCapture capture = new BlockCapture();
            capture.token = curToken;
            if (!accept(TokenPackage.IDENT)) {
                return null;
            }
            Identifier name = new Identifier();
            name.token = curToken;
            name.value = curToken.literal();
            capture.name = name;
            return capture;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseAssignmentOperator
    Expression parseAssignmentOperator(Expression left) {
        if (trace) {
            ParserPackage.trace(this, "parseAssignmentOperator");
        }
        try {
            int assignIndex = curToken.literal().lastIndexOf('=');
            if (assignIndex < 0) {
                return null;
            }
            InfixExpression newInf = new InfixExpression();
            newInf.left = left;
            newInf.operator = curToken.literal().substring(0, assignIndex);
            Assignment assign = new Assignment();
            assign.token = curToken;
            assign.left = left;
            nextToken();
            newInf.right = parseExpression(ParserPackage.PREC_LOWEST);
            assign.right = newInf;
            return assign;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseAssignment
    Expression parseAssignment(Expression left) {
        if (trace) {
            ParserPackage.trace(this, "parseAssignment");
        }
        try {
            if (left instanceof Identifier
                    || left instanceof Global
                    || left instanceof IndexExpression
                    || left instanceof InstanceVariable
                    || left instanceof ExpressionList) {
                // assignable
            } else if (left instanceof Keyword__FILE__) {
                go.token.Position epos = file.position(pos);
                errors.add(new RuntimeException(epos.string() + ": Can't assign to __FILE__"));
                return null;
            } else {
                expectError(TokenPackage.EOF);
                return null;
            }

            Assignment assign = new Assignment();
            assign.token = curToken;
            assign.left = left;
            nextToken();
            Expression expr = parseExpression(ParserPackage.PREC_LOWEST);
            if (!(expr instanceof ConditionalExpression right)) {
                assign.right = expr;
                return assign;
            }
            if (!(right.consequence.statements.get(0) instanceof ExpressionStatement expStmt)) {
                errors.add(new RuntimeException("malformed AST in assignment"));
                return null;
            }
            assign.right = expStmt.expression;
            ConditionalExpression cond = new ConditionalExpression();
            cond.token = right.token;
            cond.condition = right.condition;
            BlockStatement consequence = new BlockStatement();
            consequence.statements = new ArrayList<>();
            ExpressionStatement stmt = new ExpressionStatement();
            stmt.expression = assign;
            consequence.statements.add(stmt);
            cond.consequence = consequence;

            return cond;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseInstanceVariable
    Expression parseInstanceVariable() {
        if (trace) {
            ParserPackage.trace(this, "parseInstanceVariable");
        }
        try {
            InstanceVariable instanceVariable = new InstanceVariable();
            instanceVariable.token = curToken;
            if (!accept(TokenPackage.IDENT)) {
                return null;
            }
            instanceVariable.name = (Identifier) parseIdentifier();
            return instanceVariable;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseNilLiteral
    Expression parseNilLiteral() {
        if (trace) {
            ParserPackage.trace(this, "parseNilLiteral");
        }
        try {
            Nil nil = new Nil();
            nil.token = curToken;
            return nil;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseIdentifier
    Expression parseIdentifier() {
        if (trace) {
            ParserPackage.trace(this, "parseIdentifier");
        }
        try {
            Identifier ident = new Identifier();
            ident.token = curToken;
            ident.value = curToken.literal();
            return ident;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseGlobal
    Expression parseGlobal() {
        if (trace) {
            ParserPackage.trace(this, "parseGlobal");
        }
        try {
            Global global = new Global();
            global.token = curToken;
            global.value = curToken.literal();
            return global;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseScopedIdentifierExpression
    Expression parseScopedIdentifierExpression(Expression outer) {
        if (trace) {
            ParserPackage.trace(this, "parseScopedIdentifierExpression");
        }
        try {
            if (!(outer instanceof Identifier ident)) {
                return parseMethodCall(outer);
            }

            ScopedIdentifier scopedIdent = new ScopedIdentifier();
            scopedIdent.token = curToken;
            scopedIdent.outer = ident;
            nextToken();
            scopedIdent.inner = parseExpression(ParserPackage.PREC_LOWEST);
            return scopedIdent;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseSelf
    Expression parseSelf() {
        if (trace) {
            ParserPackage.trace(this, "parseSelf");
        }
        try {
            Self self = new Self();
            self.token = curToken;
            if (peekTokenOneOf(TokenPackage.IF, TokenPackage.UNLESS)) {
                return self;
            }
            if (!peekTokenOneOf(TokenPackage.NEWLINE, TokenPackage.SEMICOLON, TokenPackage.DOT, TokenPackage.EOF)) {
                peekError(TokenPackage.NEWLINE, TokenPackage.SEMICOLON, TokenPackage.DOT, TokenPackage.EOF);
                return null;
            }
            return self;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseKeyword__FILE__
    Expression parseKeyword__FILE__() {
        if (trace) {
            ParserPackage.trace(this, "parseKeyword__FILE__");
        }
        try {
            Keyword__FILE__ file = new Keyword__FILE__();
            file.token = curToken;
            file.filename = this.file.name();
            return file;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseYield
    Expression parseYield() {
        if (trace) {
            ParserPackage.trace(this, "parseYield");
        }
        try {
            YieldExpression yield = new YieldExpression();
            yield.token = curToken;
            nextToken();
            if (currentTokenIs(TokenPackage.LPAREN)) {
                nextToken();
                yield.arguments = parseCallArguments(TokenPackage.RPAREN);
                nextToken();
                return yield;
            }
            yield.arguments = parseCallArguments(TokenPackage.SEMICOLON, TokenPackage.NEWLINE);
            return yield;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseIntegerLiteral
    Expression parseIntegerLiteral() {
        if (trace) {
            ParserPackage.trace(this, "parseIntegerLiteral");
        }
        try {
            IntegerLiteral lit = new IntegerLiteral();
            lit.token = curToken;
            long value;
            try {
                value = parseGoInt(ParserPackage.integerLiteralReplacer.apply(curToken.literal()));
            } catch (NumberFormatException e) {
                String quoted = "\"" + curToken.literal().replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
                errors.add(new RuntimeException("could not parse " + quoted + " as integer"));
                return null;
            }
            lit.value = value;
            return lit;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    /** Mirrors Go's {@code strconv.ParseInt(s, 0, 64)} (underscores already removed by the caller). */
    private static long parseGoInt(String s) {
        boolean neg = false;
        String digits = s;
        if (!digits.isEmpty() && (digits.charAt(0) == '+' || digits.charAt(0) == '-')) {
            neg = digits.charAt(0) == '-';
            digits = digits.substring(1);
        }
        int base = 10;
        if (digits.length() > 1 && digits.charAt(0) == '0') {
            switch (digits.charAt(1)) {
                case 'x', 'X' -> {
                    base = 16;
                    digits = digits.substring(2);
                }
                case 'b', 'B' -> {
                    base = 2;
                    digits = digits.substring(2);
                }
                case 'o', 'O' -> {
                    base = 8;
                    digits = digits.substring(2);
                }
                default -> {
                    base = 8;
                    digits = digits.substring(1);
                }
            }
        }
        if (digits.isEmpty()) {
            throw new NumberFormatException(s);
        }
        for (int i = 0; i < digits.length(); i++) {
            char c = digits.charAt(i);
            if (c >= 128 || Character.digit(c, base) < 0) {
                throw new NumberFormatException(s);
            }
        }
        return Long.parseLong(neg ? "-" + digits : digits, base);
    }

    // go: parser.parser.parseStringLiteral
    Expression parseStringLiteral() {
        if (trace) {
            ParserPackage.trace(this, "parseStringLiteral");
        }
        try {
            StringLiteral lit = new StringLiteral();
            lit.token = curToken;
            lit.value = curToken.literal();
            return lit;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseSymbolLiteral
    Expression parseSymbolLiteral() {
        if (trace) {
            ParserPackage.trace(this, "parseSymbolLiteral");
        }
        try {
            SymbolLiteral symbol = new SymbolLiteral();
            symbol.token = curToken;
            if (!acceptOneOf(TokenPackage.IDENT, TokenPackage.STRING)) {
                return null;
            }
            Expression val = parseExpression(ParserPackage.PREC_HIGHEST);
            symbol.value = val;
            return symbol;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseArrayLiteral
    Expression parseArrayLiteral() {
        if (trace) {
            ParserPackage.trace(this, "parseArrayLiteral");
        }
        try {
            ArrayLiteral array = new ArrayLiteral();
            array.token = curToken;

            nextToken();
            array.elements = parseExpressionList(TokenPackage.RBRACKET);
            array.rbracket = curToken;
            return array;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseBoolean
    Expression parseBoolean() {
        if (trace) {
            ParserPackage.trace(this, "parseBoolean");
        }
        try {
            Boolean_ b = new Boolean_();
            b.token = curToken;
            b.value = currentTokenIs(TokenPackage.TRUE);
            return b;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseHash
    Expression parseHash() {
        HashLiteral hash = new HashLiteral();
        hash.token = curToken;
        hash.map = new java.util.LinkedHashMap<>();
        if (trace) {
            ParserPackage.trace(this, "parseHash");
        }
        try {
            nextToken();

            if (currentTokenIs(TokenPackage.RBRACE)) {
                hash.rbrace = curToken;
                return hash;
            }

            var kv = parseKeyValue();
            if (kv.isEmpty()) {
                return null;
            }
            hash.map.put(kv.get().getKey(), kv.get().getValue());

            while (peekTokenIs(TokenPackage.COMMA)) {
                consume(TokenPackage.COMMA);
                var next = parseKeyValue();
                if (next.isEmpty()) {
                    return null;
                }
                hash.map.put(next.get().getKey(), next.get().getValue());
            }

            if (!accept(TokenPackage.RBRACE)) {
                return null;
            }
            hash.rbrace = curToken;
            return hash;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseKeyValue
    java.util.Optional<java.util.Map.Entry<Expression, Expression>> parseKeyValue() {
        Expression key = parseExpression(ParserPackage.PREC_ASSIGNMENT);
        if (!consume(TokenPackage.HASHROCKET)) {
            return java.util.Optional.empty();
        }
        Expression val = parseExpression(ParserPackage.PREC_ASSIGNMENT);
        // SimpleEntry (unlike Map.entry) allows null key/value, as Go's nil interfaces
        return java.util.Optional.of(new java.util.AbstractMap.SimpleEntry<>(key, val));
    }

    // go: parser.parser.parseBlock
    Expression parseBlock() {
        if (trace) {
            ParserPackage.trace(this, "parseBlock");
        }
        try {
            BlockExpression block = new BlockExpression();
            block.token = curToken;
            if (peekTokenIs(TokenPackage.PIPE)) {
                block.parameters = parseParameters(TokenPackage.PIPE, TokenPackage.PIPE);
            }

            if (peekTokenOneOf(TokenPackage.NEWLINE, TokenPackage.SEMICOLON)) {
                acceptOneOf(TokenPackage.NEWLINE, TokenPackage.SEMICOLON);
            }

            int endToken = TokenPackage.RBRACE;
            if (block.token.type() == TokenPackage.DO) {
                endToken = TokenPackage.END;
            }

            block.body = parseBlockStatement(endToken);
            nextToken();
            block.endToken = curToken;
            return block;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parsePrefixExpression
    Expression parsePrefixExpression() {
        if (trace) {
            ParserPackage.trace(this, "parsePrefixExpression");
        }
        try {
            PrefixExpression expression = new PrefixExpression();
            expression.token = curToken;
            expression.operator = curToken.literal();
            nextToken();
            expression.right = parseExpression(ParserPackage.PREC_PREFIX);
            return expression;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseInfixExpression
    Expression parseInfixExpression(Expression left) {
        if (trace) {
            ParserPackage.trace(this, "parseInfixExpression");
        }
        try {
            InfixExpression expression = new InfixExpression();
            expression.token = curToken;
            expression.operator = curToken.literal();
            expression.left = left;
            int precedence = curPrecedence();
            nextToken();
            expression.right = parseExpression(precedence);
            return expression;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseIndexExpression
    Expression parseIndexExpression(Expression left) {
        if (trace) {
            ParserPackage.trace(this, "parseIndexExpression");
        }
        try {
            IndexExpression exp = new IndexExpression();
            exp.token = curToken;
            exp.left = left;

            nextToken();
            exp.index = parseExpression(ParserPackage.PREC_LOWEST);
            if (exp.index instanceof ExpressionList elist) {
                exp.index = elist.get(0);
                exp.length = elist.get(1);
            }

            if (!accept(TokenPackage.RBRACKET)) {
                return null;
            }
            return exp;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseGroupedExpression
    Expression parseGroupedExpression() {
        if (trace) {
            ParserPackage.trace(this, "parseGroupedExpression");
        }
        try {
            nextToken();
            Expression exp = parseExpression(ParserPackage.PREC_LOWEST);
            if (!accept(TokenPackage.RPAREN)) {
                return null;
            }
            return exp;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseIfExpression
    Expression parseIfExpression() {
        if (trace) {
            ParserPackage.trace(this, "parseIfExpression");
        }
        try {
            ConditionalExpression expression = new ConditionalExpression();
            expression.token = curToken;
            nextToken();
            expression.condition = parseExpression(ParserPackage.PREC_LOWEST);
            if (peekTokenIs(TokenPackage.THEN)) {
                accept(TokenPackage.THEN);
            }

            if (!peekTokenOneOf(TokenPackage.NEWLINE, TokenPackage.SEMICOLON)) {
                String msg = "could not parse if expression: unexpected token "
                    + token.Type.string(peekToken.type()) + ": '" + peekToken.literal() + "'";
                unexpectedTokenError cause = new unexpectedTokenError();
                cause.expectedTokens = List.of(TokenPackage.NEWLINE, TokenPackage.SEMICOLON);
                cause.actualToken = peekToken.type();
                errors.add(new RuntimeException(msg, cause)); // errors.Wrap(cause, msg)
                return null;
            }
            acceptOneOf(TokenPackage.NEWLINE, TokenPackage.SEMICOLON);
            BlockStatement consequence = parseBlockStatement(TokenPackage.ELSE);
            expression.consequence = consequence;
            if (peekTokenIs(TokenPackage.ELSE)) {
                accept(TokenPackage.ELSE);
                accept(TokenPackage.NEWLINE);
                expression.alternative = parseBlockStatement();
            }
            accept(TokenPackage.END);
            expression.endToken = curToken;
            return expression;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseTenaryIfExpression
    Expression parseTenaryIfExpression(Expression condition) {
        if (trace) {
            ParserPackage.trace(this, "parseTenaryIfExpression");
        }
        try {
            ConditionalExpression expression = new ConditionalExpression();
            expression.token = curToken;
            nextToken();
            expression.condition = condition;
            ExpressionStatement thenStmt = new ExpressionStatement();
            thenStmt.expression = parseExpression(ParserPackage.PREC_TENARY);
            expression.consequence = new BlockStatement();
            expression.consequence.statements = new ArrayList<>(List.of(thenStmt));
            consume(TokenPackage.COLON);
            ExpressionStatement elseStmt = new ExpressionStatement();
            elseStmt.expression = parseExpression(ParserPackage.PREC_LOWEST);
            expression.alternative = new BlockStatement();
            expression.alternative.statements = new ArrayList<>(List.of(elseStmt));
            return expression;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseModifierConditionalExpression
    Expression parseModifierConditionalExpression(Expression left) {
        if (trace) {
            ParserPackage.trace(this, "parseModifierConditionalExpression");
        }
        try {
            ConditionalExpression expression = new ConditionalExpression();
            expression.token = curToken;
            nextToken();
            expression.condition = parseExpression(ParserPackage.PREC_LOWEST);

            ExpressionStatement stmt = new ExpressionStatement();
            stmt.expression = left;
            expression.consequence = new BlockStatement();
            expression.consequence.statements = new ArrayList<>(List.of(stmt));
            return expression;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseLoopExpression
    Expression parseLoopExpression() {
        if (trace) {
            ParserPackage.trace(this, "parseLoopExpression");
        }
        try {
            LoopExpression loop = new LoopExpression();
            loop.token = curToken;
            nextToken();
            loop.condition = parseExpression(ParserPackage.PREC_BLOCK_DO);
            if (peekTokenIs(TokenPackage.DO)) {
                accept(TokenPackage.DO);
            }
            loop.block = parseBlockStatement(TokenPackage.END);
            nextToken();
            return loop;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseModule
    Expression parseModule() {
        if (trace) {
            ParserPackage.trace(this, "parseModule");
        }
        try {
            ModuleExpression expr = new ModuleExpression();
            expr.token = curToken;
            if (!accept(TokenPackage.CONST)) {
                return null;
            }
            Identifier name = new Identifier();
            name.token = curToken;
            name.value = curToken.literal();
            expr.name = name;

            if (!acceptOneOf(TokenPackage.NEWLINE, TokenPackage.SEMICOLON)) {
                return null;
            }

            expr.body = parseBlockStatement();

            if (!accept(TokenPackage.END)) {
                return null;
            }
            expr.endToken = curToken;
            return expr;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseClass
    Expression parseClass() {
        if (trace) {
            ParserPackage.trace(this, "parseClass");
        }
        try {
            ClassExpression expr = new ClassExpression();
            expr.token = curToken;
            if (!accept(TokenPackage.CONST)) {
                return null;
            }
            Identifier name = new Identifier();
            name.token = curToken;
            name.value = curToken.literal();
            expr.name = name;

            if (peekTokenIs(TokenPackage.LT)) {
                consume(TokenPackage.LT);
                expr.superClass = (Identifier) parseIdentifier();
            }

            if (!acceptOneOf(TokenPackage.NEWLINE, TokenPackage.SEMICOLON)) {
                return null;
            }

            expr.body = parseBlockStatement();

            if (!accept(TokenPackage.END)) {
                return null;
            }
            expr.endToken = curToken;
            return expr;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseFunctionLiteral
    Expression parseFunctionLiteral() {
        if (trace) {
            ParserPackage.trace(this, "parseFunctionLiteral");
        }
        try {
            FunctionLiteral lit = new FunctionLiteral();
            lit.token = curToken;

            if (!peekTokenOneOf(TokenPackage.IDENT, TokenPackage.SELF, TokenPackage.CONST)
                    && !token.Type.isOperator(peekToken.type())) {
                peekError(TokenPackage.IDENT, TokenPackage.CONST);
                return null;
            }

            if (peekTokenOneOf(TokenPackage.IDENT, TokenPackage.SELF, TokenPackage.CONST)) {
                acceptOneOf(TokenPackage.IDENT, TokenPackage.SELF, TokenPackage.CONST);
                if (peekTokenIs(TokenPackage.DOT)) {
                    Identifier receiver = new Identifier();
                    receiver.token = curToken;
                    receiver.value = curToken.literal();
                    lit.receiver = receiver;
                    accept(TokenPackage.DOT);
                    if (!peekTokenOneOf(TokenPackage.IDENT, TokenPackage.SELF, TokenPackage.CONST)
                            && !token.Type.isOperator(peekToken.type())) {
                        peekError(TokenPackage.IDENT, TokenPackage.CONST);
                        return null;
                    }
                    nextToken();
                    Identifier name = new Identifier();
                    name.token = curToken;
                    name.value = curToken.literal();
                    lit.name = name;
                } else {
                    Identifier name = new Identifier();
                    name.token = curToken;
                    name.value = curToken.literal();
                    lit.name = name;
                }
            } else {
                nextToken();
                Identifier name = new Identifier();
                name.token = curToken;
                name.value = curToken.literal();
                lit.name = name;
            }

            lit.parameters = parseParameters(TokenPackage.LPAREN, TokenPackage.RPAREN);

            if (currentTokenOneOf(TokenPackage.CAPTURE, TokenPackage.AND)) {
                Expression capture = parseBlockCapture();
                if (capture == null) {
                    return null;
                }
                lit.capturedBlock = (BlockCapture) capture;
                if (peekTokenIs(TokenPackage.RPAREN)) {
                    acceptOneOf(TokenPackage.RPAREN);
                }
            }

            if (!acceptOneOf(TokenPackage.NEWLINE, TokenPackage.SEMICOLON)) {
                return null;
            }
            lit.body = parseBlockStatement(TokenPackage.END, TokenPackage.RESCUE);
            lit.rescues = new ArrayList<>();
            while (peekTokenIs(TokenPackage.RESCUE)) {
                accept(TokenPackage.RESCUE);
                RescueBlock rescue = parseRescueBlock();
                lit.rescues.add(rescue);
            }
            if (!accept(TokenPackage.END)) {
                return null;
            }
            lit.endToken = curToken;
            java.util.function.Predicate<Node> inspect = n -> {
                if (!(n instanceof Assignment x)) {
                    return true;
                }
                if (x.left instanceof Identifier left) {
                    if (left.isConstant()) {
                        errors.add(new RuntimeException("dynamic constant assignment"));
                    }
                } else if (x.left instanceof ExpressionList left) {
                    for (Expression expr : left) {
                        if (expr instanceof Identifier ident) {
                            if (ident.isConstant()) {
                                errors.add(new RuntimeException("dynamic constant assignment"));
                            }
                        }
                    }
                }
                return true;
            };
            AstPackage.inspect(lit.body, inspect);
            return lit;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseParameters
    List<FunctionParameter> parseParameters(int startToken, int endToken) {
        if (trace) {
            ParserPackage.trace(this, "parseParameters");
        }
        try {
            boolean hasDelimiters = false;
            if (peekTokenIs(startToken)) {
                hasDelimiters = true;
                accept(startToken);
            }

            List<FunctionParameter> identifiers = new ArrayList<>();

            if (!hasDelimiters && peekTokenIs(endToken)) {
                peekError(TokenPackage.NEWLINE, TokenPackage.SEMICOLON);
                return null;
            }

            if (hasDelimiters && peekTokenIs(endToken)) {
                accept(endToken);
                return identifiers;
            }

            if (!hasDelimiters && peekTokenOneOf(TokenPackage.NEWLINE, TokenPackage.SEMICOLON)) {
                return identifiers;
            }

            if (peekTokenIs(TokenPackage.ASTERISK)) {
                accept(TokenPackage.ASTERISK);
            }
            if (peekTokenOneOf(TokenPackage.CAPTURE, TokenPackage.AND)) {
                acceptOneOf(TokenPackage.CAPTURE, TokenPackage.AND);
                return identifiers;
            }
            accept(TokenPackage.IDENT);

            Identifier firstName = new Identifier();
            firstName.token = curToken;
            firstName.value = curToken.literal();
            FunctionParameter ident = new FunctionParameter();
            ident.name = firstName;
            if (peekTokenIs(TokenPackage.ASSIGN)) {
                consume(TokenPackage.ASSIGN);
                ident.default_ = parseExpression(ParserPackage.PREC_ASSIGNMENT);
            }
            identifiers.add(ident);

            while (peekTokenIs(TokenPackage.COMMA)) {
                accept(TokenPackage.COMMA);
                if (peekTokenIs(TokenPackage.ASTERISK)) {
                    accept(TokenPackage.ASTERISK);
                }
                if (peekTokenOneOf(TokenPackage.CAPTURE, TokenPackage.AND)) {
                    acceptOneOf(TokenPackage.CAPTURE, TokenPackage.AND);
                    return identifiers;
                }
                accept(TokenPackage.IDENT);
                Identifier paramName = new Identifier();
                paramName.token = curToken;
                paramName.value = curToken.literal();
                FunctionParameter param = new FunctionParameter();
                param.name = paramName;
                if (peekTokenIs(TokenPackage.ASSIGN)) {
                    consume(TokenPackage.ASSIGN);
                    param.default_ = parseExpression(ParserPackage.PREC_PREFIX);
                }
                identifiers.add(param);
            }

            if (!hasDelimiters && peekTokenIs(endToken)) {
                peekError(endToken);
                return null;
            }

            if (hasDelimiters && peekTokenIs(endToken)) {
                accept(endToken);
            }

            return identifiers;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseBlockStatement
    BlockStatement parseBlockStatement(int... t) {
        if (trace) {
            ParserPackage.trace(this, "parseBlockStatement");
        }
        try {
            int[] terminatorTokens = new int[t.length + 1];
            terminatorTokens[0] = TokenPackage.END;
            System.arraycopy(t, 0, terminatorTokens, 1, t.length);
            BlockStatement block = new BlockStatement();
            block.token = curToken;
            block.statements = new ArrayList<>();

            while (!peekTokenOneOf(terminatorTokens)) {
                if (peekTokenIs(TokenPackage.EOF)) {
                    peekError(TokenPackage.EOF);
                    return block;
                }
                nextToken();
                Statement stmt = parseStatement();
                if (stmt != null) {
                    block.statements.add(stmt);
                }
            }

            return block;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseMethodCall
    Expression parseMethodCall(Expression context) {
        if (trace) {
            ParserPackage.trace(this, "parseMethodCall");
        }
        try {
            ContextCallExpression contextCallExpression = new ContextCallExpression();
            contextCallExpression.token = curToken;
            contextCallExpression.context = context;

            nextToken();

            if (!currentTokenOneOf(TokenPackage.IDENT, TokenPackage.CLASS)
                    && !token.Type.isOperator(curToken.type())) {
                expectError(TokenPackage.IDENT, TokenPackage.CLASS);
                return null;
            }

            Identifier function = new Identifier();
            function.token = curToken;
            function.value = curToken.literal();
            contextCallExpression.function = function;

            if (peekTokenOneOf(TokenPackage.SEMICOLON, TokenPackage.NEWLINE, TokenPackage.EOF,
                    TokenPackage.DOT, TokenPackage.SCOPE)) {
                contextCallExpression.arguments = new ArrayList<>();
                return contextCallExpression;
            }

            if (peekTokenIs(TokenPackage.LPAREN)) {
                accept(TokenPackage.LPAREN);
                nextToken();
                contextCallExpression.arguments = parseExpressionList(TokenPackage.RPAREN);
                if (peekTokenOneOf(TokenPackage.LBRACE, TokenPackage.DO)) {
                    acceptOneOf(TokenPackage.LBRACE, TokenPackage.DO);
                    contextCallExpression.block = (BlockExpression) parseBlock();
                }
                return contextCallExpression;
            }

            List<Integer> notPossible = new ArrayList<>(ParserPackage.tokensNotPossibleInCallArgs);
            notPossible.add(TokenPackage.RBRACE);
            if (peekTokenOneOf(notPossible.stream().mapToInt(Integer::intValue).toArray())) {
                return contextCallExpression;
            }

            nextToken();

            contextCallExpression.arguments = parseCallArguments(TokenPackage.LBRACE, TokenPackage.DO);
            if (currentTokenOneOf(TokenPackage.LBRACE, TokenPackage.DO)) {
                contextCallExpression.block = (BlockExpression) parseBlock();
            }
            return contextCallExpression;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseContextCallExpression
    Expression parseContextCallExpression(Expression context) {
        if (trace) {
            ParserPackage.trace(this, "parseContextCallExpression");
        }
        try {
            ContextCallExpression contextCallExpression = new ContextCallExpression();
            contextCallExpression.token = curToken;
            contextCallExpression.context = context;
            if (context instanceof Self && !currentTokenOneOf(TokenPackage.DOT, TokenPackage.SCOPE)) {
                expectError(TokenPackage.DOT, TokenPackage.SCOPE);
                return null;
            }
            if (currentTokenOneOf(TokenPackage.DOT, TokenPackage.SCOPE)) {
                nextToken();
            }

            if (!currentTokenOneOf(TokenPackage.IDENT, TokenPackage.CLASS)) {
                expectError(TokenPackage.IDENT, TokenPackage.CLASS);
                return null;
            }

            Expression function = parseIdentifier();
            Identifier ident = (Identifier) function;
            contextCallExpression.function = ident;

            if (peekTokenOneOf(TokenPackage.SEMICOLON, TokenPackage.NEWLINE, TokenPackage.DOT, TokenPackage.SCOPE)) {
                contextCallExpression.arguments = new ArrayList<>();
                return contextCallExpression;
            }

            if (peekTokenIs(TokenPackage.LPAREN)) {
                accept(TokenPackage.LPAREN);
                nextToken();
                contextCallExpression.arguments = parseExpressionList(TokenPackage.RPAREN);
                if (peekTokenOneOf(TokenPackage.LBRACE, TokenPackage.DO)) {
                    acceptOneOf(TokenPackage.LBRACE, TokenPackage.DO);
                    contextCallExpression.block = (BlockExpression) parseBlock();
                }
                return contextCallExpression;
            }

            List<Integer> notPossible = new ArrayList<>(ParserPackage.tokensNotPossibleInCallArgs);
            notPossible.add(TokenPackage.RBRACE);
            if (peekTokenOneOf(notPossible.stream().mapToInt(Integer::intValue).toArray())) {
                return contextCallExpression;
            }

            nextToken();
            contextCallExpression.arguments = parseCallArguments(TokenPackage.LBRACE, TokenPackage.DO);
            if (currentTokenOneOf(TokenPackage.LBRACE, TokenPackage.DO)) {
                contextCallExpression.block = (BlockExpression) parseBlock();
            }
            return contextCallExpression;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseCallArgument
    Expression parseCallArgument(Expression function) {
        if (trace) {
            ParserPackage.trace(this, "parseCallArgument");
        }
        try {
            if (!(function instanceof Identifier ident)) {
                // method call on any other object
                return parseContextCallExpression(function);
            }
            ContextCallExpression exp = new ContextCallExpression();
            exp.token = ident.token;
            exp.function = ident;
            if (currentTokenOneOf(TokenPackage.LBRACE, TokenPackage.DO)) {
                exp.block = (BlockExpression) parseBlock();
                return exp;
            }

            exp.arguments = parseExpressionList(TokenPackage.SEMICOLON, TokenPackage.NEWLINE, TokenPackage.SCOPE);
            if (peekTokenOneOf(TokenPackage.LBRACE, TokenPackage.DO)) {
                acceptOneOf(TokenPackage.LBRACE, TokenPackage.DO);
                exp.block = (BlockExpression) parseBlock();
            }
            return exp;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseCallBlock
    Expression parseCallBlock(Expression function) {
        if (trace) {
            ParserPackage.trace(this, "parseCallBlock");
        }
        try {
            ContextCallExpression exp = new ContextCallExpression();
            exp.token = curToken;
            exp.block = (BlockExpression) parseBlock();
            if (function instanceof Identifier fn) {
                exp.function = fn;
                return exp;
            } else if (function instanceof InfixExpression fn) {
                if (fn.right instanceof Identifier ident) {
                    exp.function = ident;
                    fn.right = exp;
                    return fn;
                }
            }
            String typeName = function == null ? "<nil>" : "*ast." + function.getClass().getSimpleName();
            errors.add(new RuntimeException(
                "could not parse call expression: expected identifier, got token '" + typeName + "'"));
            return null;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseCallExpressionWithParens
    Expression parseCallExpressionWithParens(Expression function) {
        if (trace) {
            ParserPackage.trace(this, "parseCallExpressionWithParens");
        }
        try {
            if (!(function instanceof Identifier ident)) {
                String typeName = function == null ? "<nil>" : "*ast." + function.getClass().getSimpleName();
                errors.add(new RuntimeException(
                    "could not parse call expression: expected identifier, got token '" + typeName + "'"));
                return null;
            }
            ContextCallExpression exp = new ContextCallExpression();
            exp.token = curToken;
            exp.function = ident;
            nextToken();
            exp.arguments = parseExpressionList(TokenPackage.RPAREN);
            if (peekTokenOneOf(TokenPackage.LBRACE, TokenPackage.DO)) {
                acceptOneOf(TokenPackage.LBRACE, TokenPackage.DO);
                exp.block = (BlockExpression) parseBlock();
            }
            return exp;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseCallArguments
    List<Expression> parseCallArguments(int... end) {
        if (trace) {
            ParserPackage.trace(this, "parseCallArguments");
        }
        try {
            List<Expression> list = new ArrayList<>();
            if (currentTokenOneOf(end)) {
                return list;
            }

            list.add(parseExpression(ParserPackage.PREC_ASSIGNMENT));

            while (peekTokenIs(TokenPackage.COMMA)) {
                consume(TokenPackage.COMMA);
                list.add(parseExpression(ParserPackage.PREC_ASSIGNMENT));
            }

            if (peekTokenOneOf(end)) {
                acceptOneOf(end);
            }

            return list;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.parseExpressionList
    List<Expression> parseExpressionList(int... end) {
        if (trace) {
            ParserPackage.trace(this, "parseExpressionList");
        }
        try {
            List<Expression> list = new ArrayList<>();
            if (currentTokenOneOf(end)) {
                return list;
            }

            Expression next = parseExpression(ParserPackage.PREC_IF_UNLESS);
            if (next instanceof ExpressionList elist) {
                if (peekTokenOneOf(end)) {
                    acceptOneOf(end);
                }
                return elist;
            }
            list.add(next);

            if (peekTokenOneOf(end)) {
                acceptOneOf(end);
            }

            return list;
        } finally {
            if (trace) {
                ParserPackage.un(this);
            }
        }
    }

    // go: parser.parser.peekPrecedence
    int peekPrecedence() {
        return ParserPackage.precedenceForToken(peekToken.type());
    }

    // go: parser.parser.curPrecedence
    int curPrecedence() {
        return ParserPackage.precedenceForToken(curToken.type());
    }

    // go: parser.parser.currentTokenOneOf
    boolean currentTokenOneOf(int... types) {
        for (int typ : types) {
            if (curToken.type() == typ) {
                return true;
            }
        }
        return false;
    }

    // go: parser.parser.currentTokenIs
    boolean currentTokenIs(int t) {
        return curToken.type() == t;
    }

    // go: parser.parser.peekTokenOneOf
    boolean peekTokenOneOf(int... types) {
        for (int typ : types) {
            if (peekToken.type() == typ) {
                return true;
            }
        }
        return false;
    }

    // go: parser.parser.peekTokenIs
    boolean peekTokenIs(int t) {
        return peekToken.type() == t;
    }

    // go: parser.parser.accept
    boolean accept(int t) {
        if (peekTokenIs(t)) {
            nextToken();
            return true;
        }

        peekError(t);
        return false;
    }

    // go: parser.parser.acceptOneOf
    boolean acceptOneOf(int... t) {
        if (peekTokenOneOf(t)) {
            nextToken();
            return true;
        }

        peekError(t);
        return false;
    }

    // go: parser.parser.consume
    boolean consume(int t) {
        boolean isRightToken = accept(t);
        if (isRightToken) {
            nextToken();
        }
        return isRightToken;
    }

}
