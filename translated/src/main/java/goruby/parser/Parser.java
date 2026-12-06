package goruby.parser;

import goruby.ast.ArrayLiteral;
import goruby.ast.Assignment;
import goruby.ast.BlockCapture;
import goruby.ast.BlockExpression;
import goruby.ast.BlockStatement;
import goruby.ast.Boolean_;
import goruby.ast.Comment;
import goruby.ast.ConditionalExpression;
import goruby.ast.Global;
import goruby.ast.HashLiteral;
import goruby.ast.IndexExpression;
import goruby.ast.InfixExpression;
import goruby.ast.InstanceVariable;
import goruby.ast.IntegerLiteral;
import goruby.ast.ClassExpression;
import goruby.ast.ContextCallExpression;
import goruby.ast.FunctionLiteral;
import goruby.ast.LoopExpression;
import goruby.ast.ModuleExpression;
import goruby.ast.Keyword__FILE__;
import goruby.ast.Nil;
import goruby.ast.PrefixExpression;
import goruby.ast.ScopedIdentifier;
import goruby.ast.Self;
import goruby.ast.StringLiteral;
import goruby.ast.SymbolLiteral;
import goruby.ast.YieldExpression;
import goruby.ast.ExceptionHandlingBlock;
import goruby.ast.Expression;
import goruby.ast.ExpressionList;
import goruby.ast.ExpressionStatement;
import goruby.ast.FunctionParameter;
import goruby.ast.Identifier;
import goruby.ast.Program;
import goruby.ast.RescueBlock;
import goruby.ast.ReturnStatement;
import goruby.ast.Statement;
import goruby.gotoken.FileSet;
import goruby.gotoken.Position;
import goruby.lexer.Lexer;
import goruby.lexer.Lexers;
import goruby.token.Token;
import goruby.token.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A parser parses the token emitted by the provided lexer.Lexer and returns an AST describing the parsed program. */
// go: parser.parser
final class Parser {
    goruby.gotoken.File file = null;
    Lexer l = null;
    List<Throwable> errors = new ArrayList<>();

    // Tracing/debugging
    Mode mode = new Mode(0); // parsing mode
    boolean trace = false; // == (mode & Trace != 0)
    int indent = 0; // indentation used for tracing output

    int pos = 0; // gotoken.Pos
    String lastLine = "";
    Token curToken = new Token(Type.ILLEGAL, "", 0);
    Token peekToken = new Token(Type.ILLEGAL, "", 0);

    Map<Type, PrefixParseFn> prefixParseFns = new LinkedHashMap<>();
    Map<Type, InfixParseFn> infixParseFns = new LinkedHashMap<>();

    // go: parser.parser.init
    void init(FileSet fset, String filename, byte[] src, Mode mode) {
        this.file = fset.addFile(filename, -1, src.length);

        this.l = Lexers.new_(new String(src, StandardCharsets.UTF_8));
        this.errors = new ArrayList<>();

        this.mode = mode;
        this.trace = (mode.bits() & Mode.Trace.bits()) != 0; // for convenience (trace is used frequently)

        this.prefixParseFns = new LinkedHashMap<>();
        registerPrefix(Type.IDENT, this::parseIdentifier);
        registerPrefix(Type.CONST, this::parseIdentifier);
        registerPrefix(Type.AT, this::parseInstanceVariable);
        registerPrefix(Type.INT, this::parseIntegerLiteral);
        registerPrefix(Type.STRING, this::parseStringLiteral);
        registerPrefix(Type.BANG, this::parsePrefixExpression);
        registerPrefix(Type.MINUS, this::parsePrefixExpression);
        registerPrefix(Type.TRUE, this::parseBoolean);
        registerPrefix(Type.FALSE, this::parseBoolean);
        registerPrefix(Type.LPAREN, this::parseGroupedExpression);
        registerPrefix(Type.IF, this::parseIfExpression);
        registerPrefix(Type.UNLESS, this::parseIfExpression);
        registerPrefix(Type.WHILE, this::parseLoopExpression);
        registerPrefix(Type.DEF, this::parseFunctionLiteral);
        registerPrefix(Type.SYMBEG, this::parseSymbolLiteral);
        registerPrefix(Type.LBRACKET, this::parseArrayLiteral);
        registerPrefix(Type.NIL, this::parseNilLiteral);
        registerPrefix(Type.SELF, this::parseSelf);
        registerPrefix(Type.MODULE, this::parseModule);
        registerPrefix(Type.CLASS, this::parseClass);
        registerPrefix(Type.LBRACE, this::parseHash);
        registerPrefix(Type.DO, this::parseBlock);
        registerPrefix(Type.YIELD, this::parseYield);
        registerPrefix(Type.GLOBAL, this::parseGlobal);
        registerPrefix(Type.KEYWORD__FILE__, this::parseKeyword__FILE__);
        registerPrefix(Type.BEGIN, this::parseExceptionHandlingBlock);
        registerPrefix(Type.CAPTURE, this::parseBlockCapture);

        this.infixParseFns = new LinkedHashMap<>();
        registerInfix(Type.PLUS, this::parseInfixExpression);
        registerInfix(Type.MINUS, this::parseInfixExpression);
        registerInfix(Type.SLASH, this::parseInfixExpression);
        registerInfix(Type.ASTERISK, this::parseInfixExpression);
        registerInfix(Type.MODULO, this::parseInfixExpression);
        registerInfix(Type.AND, this::parseInfixExpression);
        registerInfix(Type.PIPE, this::parseInfixExpression);
        registerInfix(Type.EQ, this::parseInfixExpression);
        registerInfix(Type.NOTEQ, this::parseInfixExpression);
        registerInfix(Type.LT, this::parseInfixExpression);
        registerInfix(Type.GT, this::parseInfixExpression);
        registerInfix(Type.LTE, this::parseInfixExpression);
        registerInfix(Type.GTE, this::parseInfixExpression);
        registerInfix(Type.LOGICALOR, this::parseInfixExpression);
        registerInfix(Type.LOGICALAND, this::parseInfixExpression);
        registerInfix(Type.SPACESHIP, this::parseInfixExpression);
        registerInfix(Type.LSHIFT, this::parseInfixExpression);
        registerInfix(Type.ASSIGN, this::parseAssignment);
        registerInfix(Type.ADDASSIGN, this::parseAssignmentOperator);
        registerInfix(Type.SUBASSIGN, this::parseAssignmentOperator);
        registerInfix(Type.MULASSIGN, this::parseAssignmentOperator);
        registerInfix(Type.DIVASSIGN, this::parseAssignmentOperator);
        registerInfix(Type.MODASSIGN, this::parseAssignmentOperator);
        registerInfix(Type.IF, this::parseModifierConditionalExpression);
        registerInfix(Type.UNLESS, this::parseModifierConditionalExpression);
        registerInfix(Type.QMARK, this::parseTenaryIfExpression);
        registerInfix(Type.LPAREN, this::parseCallExpressionWithParens);
        registerInfix(Type.IDENT, this::parseCallArgument);
        registerInfix(Type.CONST, this::parseCallArgument);
        registerInfix(Type.GLOBAL, this::parseCallArgument);
        registerInfix(Type.INT, this::parseCallArgument);
        registerInfix(Type.STRING, this::parseCallArgument);
        registerInfix(Type.SYMBEG, this::parseCallArgument);
        registerInfix(Type.CAPTURE, this::parseCallArgument);
        registerInfix(Type.SELF, this::parseCallArgument);
        registerInfix(Type.LBRACE, this::parseCallBlock);
        registerInfix(Type.DO, this::parseCallBlock);
        registerInfix(Type.DOT, this::parseMethodCall);
        registerInfix(Type.COMMA, this::parseExpressions);
        registerInfix(Type.LBRACKET, this::parseIndexExpression);
        registerInfix(Type.SCOPE, this::parseScopedIdentifierExpression);

        // Read two tokens, so curToken and peekToken are both set
        nextToken();
        nextToken();
    }

    // go: parser.parser.printTrace
    void printTrace(Object... a) {
        final String dots = ". . . . . . . . . . . . . . . . . . . . . . . . . . . . . . . . ";
        final int n = dots.length();
        Position position = file.position(pos);
        StringBuilder out = new StringBuilder();
        out.append(String.format("%5d:%3d: ", position.line, position.column));
        int i = 2 * indent;
        while (i > n) {
            out.append(dots);
            i -= n;
        }
        // i <= n
        out.append(dots, 0, i);
        // fmt.Println: operands separated by spaces
        for (int k = 0; k < a.length; k++) {
            if (k > 0) {
                out.append(' ');
            }
            out.append(a[k]);
        }
        System.out.println(out);
    }

    // go: parser.parser.registerPrefix
    void registerPrefix(Type tokenType, PrefixParseFn fn) {
        prefixParseFns.put(tokenType, fn);
    }

    // go: parser.parser.registerInfix
    void registerInfix(Type tokenType, InfixParseFn fn) {
        infixParseFns.put(tokenType, fn);
    }

    // go: parser.parser.nextToken
    void nextToken() {
        // Because of one-token look-ahead, print the previous token
        // when tracing as it provides a more readable output. The
        // very first token (!pos.IsValid()) is not initialized
        // (it is token.ILLEGAL), so don't print it.
        if (trace && pos != 0) {
            String s = curToken.type().toString();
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
        if (curToken.type() == Type.NEWLINE) {
            file.addLine(pos);
            lastLine = "";
        }
        if (l.hasNext()) {
            peekToken = l.nextToken();
        } else {
            peekToken = goruby.token.Tokens.newToken(Type.EOF, "", -1);
        }
    }

    // go: parser.parser.Errors
    List<Throwable> errors() {
        return errors;
    }

    // go: parser.parser.peekError
    void peekError(Type... t) {
        Position epos = file.position(pos);
        UnexpectedTokenError err = new UnexpectedTokenError();
        err.pos = epos;
        err.expectedTokens = new ArrayList<>(Arrays.asList(t));
        err.actualToken = peekToken.type();
        errors.add(err);
    }

    // go: parser.parser.expectError
    void expectError(Type... t) {
        Position epos = file.position(pos);
        UnexpectedTokenError err = new UnexpectedTokenError();
        err.pos = epos;
        err.expectedTokens = new ArrayList<>(Arrays.asList(t));
        err.actualToken = curToken.type();
        errors.add(err);
    }

    // go: parser.parser.noPrefixParseFnError
    void noPrefixParseFnError(Type t) {
        String msg = "no prefix parse function for type " + t + " found";
        Position epos = file.position(pos);
        if (!epos.filename.isEmpty() || epos.isValid()) {
            msg = epos + ": " + msg;
        }
        errors.add(new IllegalStateException(msg));
    }

    // go: parser.parser.ParseProgram
    Program parseProgram() {
        Program program = new Program();
        program.file = file;
        program.statements = new ArrayList<>();
        while (!currentTokenIs(Type.EOF)) {
            if (currentTokenIs(Type.NEWLINE)) {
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
            throw Parsers.newErrors("Parsing errors", errors.toArray(new Throwable[0]));
        }
        return program;
    }

    // go: parser.parser.parseStatement
    Statement parseStatement() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseStatement");
        }
        try {
            switch (curToken.type()) {
                case ILLEGAL: {
                    String msg = curToken.literal();
                    Position epos = file.position(pos);
                    if (!epos.filename.isEmpty() || epos.isValid()) {
                        msg = epos + ": " + msg;
                    }
                    errors.add(new IllegalStateException(msg));
                    return null;
                }
                case EOF:
                    expectError(Type.NEWLINE);
                    return null;
                case NEWLINE:
                    return null;
                case RETURN:
                    return parseReturnStatement();
                case HASH:
                    return parseComment();
                default:
                    return parseExpressionStatement();
            }
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseReturnStatement
    ReturnStatement parseReturnStatement() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseReturnStatement");
        }
        try {
            ReturnStatement stmt = new ReturnStatement();
            stmt.token = curToken;
            nextToken();

            if (currentTokenOneOf(Type.NEWLINE, Type.SEMICOLON)) {
                nextToken();
                return stmt;
            }

            Token valToken = curToken;
            stmt.returnValue = parseExpression(Parsers.precLowest);
            if (stmt.returnValue instanceof ExpressionList list) {
                ArrayLiteral literal = new ArrayLiteral();
                literal.elements = list;
                stmt.returnValue = literal;
            }

            if (peekTokenOneOf(Type.NEWLINE, Type.SEMICOLON)) {
                nextToken();
                return stmt;
            }

            if (!peekTokenIs(Type.COMMA)) {
                peekError(Type.COMMA);
                return null;
            }

            ArrayLiteral arr = new ArrayLiteral();
            arr.token = valToken;
            arr.elements = new ArrayList<>();
            arr.elements.add(stmt.returnValue);
            while (peekTokenIs(Type.COMMA)) {
                consume(Type.COMMA);
                arr.elements.add(parseExpression(Parsers.precLowest));
            }
            arr.rbracket = curToken;
            stmt.returnValue = arr;

            if (!acceptOneOf(Type.NEWLINE, Type.SEMICOLON)) {
                return null;
            }
            return stmt;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseExpressionStatement
    ExpressionStatement parseExpressionStatement() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseExpressionStatement");
        }
        try {
            ExpressionStatement stmt = new ExpressionStatement();
            stmt.token = curToken;
            stmt.expression = parseExpression(Parsers.precLowest);
            if (peekTokenOneOf(Type.SEMICOLON, Type.NEWLINE)) {
                nextToken();
            }
            return stmt;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseExpression
    Expression parseExpression(int precedence) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseExpression");
        }
        try {
            PrefixParseFn prefix = prefixParseFns.get(curToken.type());
            if (prefix == null) {
                noPrefixParseFnError(curToken.type());
                return null;
            }
            Expression leftExp = prefix.apply();
            while (precedence < peekPrecedence()) {
                if (leftExp == null) {
                    return null; // fail early and stop parsing
                }
                if (currentTokenOneOf(Type.NEWLINE, Type.SEMICOLON)) {
                    return leftExp;
                }
                InfixParseFn infix = infixParseFns.get(peekToken.type());
                if (infix == null) {
                    return leftExp;
                }
                nextToken();
                leftExp = infix.apply(leftExp);
            }
            return leftExp;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseComment
    Statement parseComment() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseComment");
        }
        try {
            Comment comment = new Comment();
            comment.token = curToken;
            if (!accept(Type.STRING)) {
                return null;
            }
            comment.value = curToken.literal();
            if (!peekTokenOneOf(Type.NEWLINE, Type.EOF)) {
                Position epos = file.position(pos);
                errors.add(new IllegalStateException(epos + ": Expected newline or eof after comment"));
                return null;
            }

            if ((mode.bits() & Mode.ParseComments.bits()) == 0) {
                return null;
            }
            return comment;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseExceptionHandlingBlock
    Expression parseExceptionHandlingBlock() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseExceptionHandlingBlock");
        }
        try {
            ExceptionHandlingBlock block = new ExceptionHandlingBlock();
            block.beginToken = curToken;
            if (!accept(Type.NEWLINE)) {
                return null;
            }
            block.tryBody = parseBlockStatement(Type.END, Type.RESCUE);
            block.rescues = new ArrayList<>();
            while (peekTokenIs(Type.RESCUE)) {
                accept(Type.RESCUE);
                RescueBlock rescue = parseRescueBlock();
                block.rescues.add(rescue);
            }
            if (!accept(Type.END)) {
                return null;
            }
            block.endToken = curToken;
            return block;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseRescueBlock
    RescueBlock parseRescueBlock() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseRescueBlock");
        }
        try {
            RescueBlock block = new RescueBlock();
            block.token = curToken;
            List<Identifier> classes = new ArrayList<>();
            while (peekTokenIs(Type.CONST)) {
                accept(Type.CONST);
                Identifier class_ = new Identifier();
                class_.token = curToken;
                class_.value = curToken.literal();
                classes.add(class_);
                if (peekTokenIs(Type.COMMA)) {
                    accept(Type.COMMA);
                }
            }
            block.exceptionClasses = classes;

            if (peekTokenIs(Type.HASHROCKET)) {
                accept(Type.HASHROCKET);
                if (!accept(Type.IDENT)) {
                    return null;
                }
                Identifier exception = new Identifier();
                exception.token = curToken;
                exception.value = curToken.literal();
                block.exception = exception;
            }
            if (!accept(Type.NEWLINE)) {
                return null;
            }
            block.body = parseBlockStatement(Type.END);
            return block;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseExpressions
    Expression parseExpressions(Expression left) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseExpressions");
        }
        try {
            nextToken();
            ExpressionList elements = new ExpressionList();
            elements.add(left);
            Expression next = parseExpression(Parsers.precAssignment);
            elements.add(next);
            while (peekTokenIs(Type.COMMA)) {
                consume(Type.COMMA);
                next = parseExpression(Parsers.precAssignment);
                elements.add(next);
            }
            return elements;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseBlockCapture
    Expression parseBlockCapture() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseBlockCapture");
        }
        try {
            BlockCapture capture = new BlockCapture();
            capture.token = curToken;
            if (!accept(Type.IDENT)) {
                return null;
            }
            Identifier name = new Identifier();
            name.token = curToken;
            name.value = curToken.literal();
            capture.name = name;
            return capture;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseAssignmentOperator
    Expression parseAssignmentOperator(Expression left) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseAssignmentOperator");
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
            newInf.right = parseExpression(Parsers.precLowest);
            assign.right = newInf;
            return assign;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseAssignment
    Expression parseAssignment(Expression left) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseAssignment");
        }
        try {
            if (left instanceof Identifier
                    || left instanceof Global
                    || left instanceof IndexExpression
                    || left instanceof InstanceVariable
                    || left instanceof ExpressionList) {
                // assignable
            } else if (left instanceof Keyword__FILE__) {
                Position epos = file.position(pos);
                errors.add(new IllegalStateException(epos + ": Can't assign to __FILE__"));
                return null;
            } else {
                expectError(Type.EOF);
                return null;
            }

            Assignment assign = new Assignment();
            assign.token = curToken;
            assign.left = left;
            nextToken();
            Expression expr = parseExpression(Parsers.precLowest);
            if (!(expr instanceof ConditionalExpression right)) {
                assign.right = expr;
                return assign;
            }
            if (!(right.consequence.statements.get(0) instanceof ExpressionStatement expStmt)) {
                errors.add(new IllegalStateException("malformed AST in assignment"));
                return null;
            }
            assign.right = expStmt.expression;
            ConditionalExpression cond = new ConditionalExpression();
            cond.token = right.token;
            cond.condition = right.condition;
            BlockStatement consequence = new BlockStatement();
            ExpressionStatement inner = new ExpressionStatement();
            inner.expression = assign;
            consequence.statements = new ArrayList<>(List.of(inner));
            cond.consequence = consequence;

            return cond;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseInstanceVariable
    Expression parseInstanceVariable() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseInstanceVariable");
        }
        try {
            InstanceVariable instanceVariable = new InstanceVariable();
            instanceVariable.token = curToken;
            if (!accept(Type.IDENT)) {
                return null;
            }
            instanceVariable.name = (Identifier) parseIdentifier();
            return instanceVariable;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseNilLiteral
    Expression parseNilLiteral() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseNilLiteral");
        }
        try {
            Nil nil = new Nil();
            nil.token = curToken;
            return nil;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseIdentifier
    Expression parseIdentifier() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseIdentifier");
        }
        try {
            Identifier ident = new Identifier();
            ident.token = curToken;
            ident.value = curToken.literal();
            return ident;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseGlobal
    Expression parseGlobal() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseGlobal");
        }
        try {
            Global global = new Global();
            global.token = curToken;
            global.value = curToken.literal();
            return global;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseScopedIdentifierExpression
    Expression parseScopedIdentifierExpression(Expression outer) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseScopedIdentifierExpression");
        }
        try {
            if (!(outer instanceof Identifier ident)) {
                return parseMethodCall(outer);
            }

            ScopedIdentifier scopedIdent = new ScopedIdentifier();
            scopedIdent.token = curToken;
            scopedIdent.outer = ident;
            nextToken();
            scopedIdent.inner = parseExpression(Parsers.precLowest);
            return scopedIdent;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseSelf
    Expression parseSelf() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseSelf");
        }
        try {
            Self self = new Self();
            self.token = curToken;
            if (peekTokenOneOf(Type.IF, Type.UNLESS)) {
                return self;
            }
            if (!peekTokenOneOf(Type.NEWLINE, Type.SEMICOLON, Type.DOT, Type.EOF)) {
                peekError(Type.NEWLINE, Type.SEMICOLON, Type.DOT, Type.EOF);
                return null;
            }
            return self;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseKeyword__FILE__
    Expression parseKeyword__FILE__() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseKeyword__FILE__");
        }
        try {
            Keyword__FILE__ fileKeyword = new Keyword__FILE__();
            fileKeyword.token = curToken;
            fileKeyword.filename = file.name();
            return fileKeyword;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseYield
    Expression parseYield() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseYield");
        }
        try {
            YieldExpression yieldExpr = new YieldExpression();
            yieldExpr.token = curToken;
            nextToken();
            if (currentTokenIs(Type.LPAREN)) {
                nextToken();
                yieldExpr.arguments = parseCallArguments(Type.RPAREN);
                nextToken();
                return yieldExpr;
            }
            yieldExpr.arguments = parseCallArguments(Type.SEMICOLON, Type.NEWLINE);
            return yieldExpr;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseIntegerLiteral
    Expression parseIntegerLiteral() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseIntegerLiteral");
        }
        try {
            IntegerLiteral lit = new IntegerLiteral();
            lit.token = curToken;
            long value;
            try {
                value = parseGoInt(curToken.literal().replace("_", ""));
            } catch (NumberFormatException e) {
                errors.add(new IllegalStateException("could not parse \"" + curToken.literal() + "\" as integer"));
                return null;
            }
            lit.value = value;
            return lit;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    /** strconv.ParseInt(s, 0, 64): optional sign, base from prefix (0x, 0b, 0o, leading 0 = octal). */
    private static long parseGoInt(String s) {
        boolean negative = false;
        String digits = s;
        if (digits.startsWith("+") || digits.startsWith("-")) {
            negative = digits.charAt(0) == '-';
            digits = digits.substring(1);
        }
        int base = 10;
        if (digits.length() > 1 && digits.charAt(0) == '0') {
            char c = Character.toLowerCase(digits.charAt(1));
            if (c == 'x') {
                base = 16;
                digits = digits.substring(2);
            } else if (c == 'b') {
                base = 2;
                digits = digits.substring(2);
            } else if (c == 'o') {
                base = 8;
                digits = digits.substring(2);
            } else {
                base = 8;
                digits = digits.substring(1);
            }
        }
        if (digits.isEmpty() || digits.charAt(0) == '+' || digits.charAt(0) == '-') {
            throw new NumberFormatException(s);
        }
        return Long.parseLong(negative ? "-" + digits : digits, base);
    }

    // go: parser.parser.parseStringLiteral
    Expression parseStringLiteral() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseStringLiteral");
        }
        try {
            StringLiteral lit = new StringLiteral();
            lit.token = curToken;
            lit.value = curToken.literal();
            return lit;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseSymbolLiteral
    Expression parseSymbolLiteral() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseSymbolLiteral");
        }
        try {
            SymbolLiteral symbol = new SymbolLiteral();
            symbol.token = curToken;
            if (!acceptOneOf(Type.IDENT, Type.STRING)) {
                return null;
            }
            symbol.value = parseExpression(Parsers.precHighest);
            return symbol;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseArrayLiteral
    Expression parseArrayLiteral() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseArrayLiteral");
        }
        try {
            ArrayLiteral array = new ArrayLiteral();
            array.token = curToken;

            nextToken();
            array.elements = parseExpressionList(Type.RBRACKET);
            array.rbracket = curToken;
            return array;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseBoolean
    Expression parseBoolean() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseBoolean");
        }
        try {
            Boolean_ bool = new Boolean_();
            bool.token = curToken;
            bool.value = currentTokenIs(Type.TRUE);
            return bool;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseHash
    Expression parseHash() {
        HashLiteral hash = new HashLiteral();
        hash.token = curToken;
        hash.map = new LinkedHashMap<>();
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseHash");
        }
        try {
            nextToken();

            if (currentTokenIs(Type.RBRACE)) {
                hash.rbrace = curToken;
                return hash;
            }

            Optional<Map.Entry<Expression, Expression>> kv = parseKeyValue();
            if (kv.isEmpty()) {
                return null;
            }
            hash.map.put(kv.get().getKey(), kv.get().getValue());

            while (peekTokenIs(Type.COMMA)) {
                consume(Type.COMMA);
                kv = parseKeyValue();
                if (kv.isEmpty()) {
                    return null;
                }
                hash.map.put(kv.get().getKey(), kv.get().getValue());
            }

            if (!accept(Type.RBRACE)) {
                return null;
            }
            hash.rbrace = curToken;
            return hash;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseKeyValue
    Optional<Map.Entry<Expression, Expression>> parseKeyValue() {
        Expression key = parseExpression(Parsers.precAssignment);
        if (!consume(Type.HASHROCKET)) {
            return Optional.empty();
        }
        Expression val = parseExpression(Parsers.precAssignment);
        return Optional.of(new java.util.AbstractMap.SimpleEntry<>(key, val));
    }

    // go: parser.parser.parseBlock
    Expression parseBlock() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseBlock");
        }
        try {
            BlockExpression block = new BlockExpression();
            block.token = curToken;
            if (peekTokenIs(Type.PIPE)) {
                block.parameters = parseParameters(Type.PIPE, Type.PIPE);
            }

            if (peekTokenOneOf(Type.NEWLINE, Type.SEMICOLON)) {
                acceptOneOf(Type.NEWLINE, Type.SEMICOLON);
            }

            Type endToken = Type.RBRACE;
            if (block.token.type() == Type.DO) {
                endToken = Type.END;
            }

            block.body = parseBlockStatement(endToken);
            nextToken();
            block.endToken = curToken;
            return block;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parsePrefixExpression
    Expression parsePrefixExpression() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parsePrefixExpression");
        }
        try {
            PrefixExpression expression = new PrefixExpression();
            expression.token = curToken;
            expression.operator = curToken.literal();
            nextToken();
            expression.right = parseExpression(Parsers.precPrefix);
            return expression;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseInfixExpression
    Expression parseInfixExpression(Expression left) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseInfixExpression");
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
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseIndexExpression
    Expression parseIndexExpression(Expression left) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseIndexExpression");
        }
        try {
            IndexExpression exp = new IndexExpression();
            exp.token = curToken;
            exp.left = left;

            nextToken();
            exp.index = parseExpression(Parsers.precLowest);
            if (exp.index instanceof ExpressionList elist) {
                exp.index = elist.get(0);
                exp.length = elist.get(1);
            }

            if (!accept(Type.RBRACKET)) {
                return null;
            }
            return exp;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseGroupedExpression
    Expression parseGroupedExpression() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseGroupedExpression");
        }
        try {
            nextToken();
            Expression exp = parseExpression(Parsers.precLowest);
            if (!accept(Type.RPAREN)) {
                return null;
            }
            return exp;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseIfExpression
    Expression parseIfExpression() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseIfExpression");
        }
        try {
            ConditionalExpression expression = new ConditionalExpression();
            expression.token = curToken;
            nextToken();
            expression.condition = parseExpression(Parsers.precLowest);
            if (peekTokenIs(Type.THEN)) {
                accept(Type.THEN);
            }

            if (!peekTokenOneOf(Type.NEWLINE, Type.SEMICOLON)) {
                String msg = "could not parse if expression: unexpected token "
                        + peekToken.type() + ": '" + peekToken.literal() + "'";
                UnexpectedTokenError cause = new UnexpectedTokenError();
                cause.expectedTokens = new ArrayList<>(List.of(Type.NEWLINE, Type.SEMICOLON));
                cause.actualToken = peekToken.type();
                errors.add(new IllegalStateException(msg, cause));
                return null;
            }
            acceptOneOf(Type.NEWLINE, Type.SEMICOLON);
            BlockStatement consequence = parseBlockStatement(Type.ELSE);
            expression.consequence = consequence;
            if (peekTokenIs(Type.ELSE)) {
                accept(Type.ELSE);
                accept(Type.NEWLINE);
                expression.alternative = parseBlockStatement();
            }
            accept(Type.END);
            expression.endToken = curToken;
            return expression;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseTenaryIfExpression
    Expression parseTenaryIfExpression(Expression condition) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseTenaryIfExpression");
        }
        try {
            ConditionalExpression expression = new ConditionalExpression();
            expression.token = curToken;
            nextToken();
            expression.condition = condition;
            ExpressionStatement consequenceStmt = new ExpressionStatement();
            consequenceStmt.expression = parseExpression(Parsers.precTenary);
            BlockStatement consequence = new BlockStatement();
            consequence.statements = new ArrayList<>(List.of(consequenceStmt));
            expression.consequence = consequence;
            consume(Type.COLON);
            ExpressionStatement alternativeStmt = new ExpressionStatement();
            alternativeStmt.expression = parseExpression(Parsers.precLowest);
            BlockStatement alternative = new BlockStatement();
            alternative.statements = new ArrayList<>(List.of(alternativeStmt));
            expression.alternative = alternative;
            return expression;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseModifierConditionalExpression
    Expression parseModifierConditionalExpression(Expression left) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseModifierConditionalExpression");
        }
        try {
            ConditionalExpression expression = new ConditionalExpression();
            expression.token = curToken;
            nextToken();
            expression.condition = parseExpression(Parsers.precLowest);

            ExpressionStatement stmt = new ExpressionStatement();
            stmt.expression = left;
            BlockStatement consequence = new BlockStatement();
            consequence.statements = new ArrayList<>(List.of(stmt));
            expression.consequence = consequence;
            return expression;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseLoopExpression
    Expression parseLoopExpression() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseLoopExpression");
        }
        try {
            LoopExpression loop = new LoopExpression();
            loop.token = curToken;
            nextToken();
            loop.condition = parseExpression(Parsers.precBlockDo);
            if (peekTokenIs(Type.DO)) {
                accept(Type.DO);
            }
            loop.block = parseBlockStatement(Type.END);
            nextToken();
            return loop;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseModule
    Expression parseModule() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseModule");
        }
        try {
            ModuleExpression expr = new ModuleExpression();
            expr.token = curToken;
            if (!accept(Type.CONST)) {
                return null;
            }
            Identifier name = new Identifier();
            name.token = curToken;
            name.value = curToken.literal();
            expr.name = name;

            if (!acceptOneOf(Type.NEWLINE, Type.SEMICOLON)) {
                return null;
            }

            expr.body = parseBlockStatement();

            if (!accept(Type.END)) {
                return null;
            }
            expr.endToken = curToken;
            return expr;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseClass
    Expression parseClass() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseClass");
        }
        try {
            ClassExpression expr = new ClassExpression();
            expr.token = curToken;
            if (!accept(Type.CONST)) {
                return null;
            }
            Identifier name = new Identifier();
            name.token = curToken;
            name.value = curToken.literal();
            expr.name = name;

            if (peekTokenIs(Type.LT)) {
                consume(Type.LT);
                expr.superClass = (Identifier) parseIdentifier();
            }

            if (!acceptOneOf(Type.NEWLINE, Type.SEMICOLON)) {
                return null;
            }

            expr.body = parseBlockStatement();

            if (!accept(Type.END)) {
                return null;
            }
            expr.endToken = curToken;
            return expr;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseFunctionLiteral
    Expression parseFunctionLiteral() {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseFunctionLiteral");
        }
        try {
            FunctionLiteral lit = new FunctionLiteral();
            lit.token = curToken;

            if (!peekTokenOneOf(Type.IDENT, Type.SELF, Type.CONST) && !peekToken.type().isOperator()) {
                peekError(Type.IDENT, Type.CONST);
                return null;
            }

            if (peekTokenOneOf(Type.IDENT, Type.SELF, Type.CONST)) {
                acceptOneOf(Type.IDENT, Type.SELF, Type.CONST);
                if (peekTokenIs(Type.DOT)) {
                    Identifier receiver = new Identifier();
                    receiver.token = curToken;
                    receiver.value = curToken.literal();
                    lit.receiver = receiver;
                    accept(Type.DOT);
                    if (!peekTokenOneOf(Type.IDENT, Type.SELF, Type.CONST) && !peekToken.type().isOperator()) {
                        peekError(Type.IDENT, Type.CONST);
                        return null;
                    }
                    nextToken();
                }
            } else {
                nextToken();
            }
            Identifier fnName = new Identifier();
            fnName.token = curToken;
            fnName.value = curToken.literal();
            lit.name = fnName;

            lit.parameters = parseParameters(Type.LPAREN, Type.RPAREN);

            if (currentTokenOneOf(Type.CAPTURE, Type.AND)) {
                Expression capture = parseBlockCapture();
                if (capture == null) {
                    return null;
                }
                lit.capturedBlock = (BlockCapture) capture;
                if (peekTokenIs(Type.RPAREN)) {
                    acceptOneOf(Type.RPAREN);
                }
            }

            if (!acceptOneOf(Type.NEWLINE, Type.SEMICOLON)) {
                return null;
            }
            lit.body = parseBlockStatement(Type.END, Type.RESCUE);
            lit.rescues = new ArrayList<>();
            while (peekTokenIs(Type.RESCUE)) {
                accept(Type.RESCUE);
                RescueBlock rescue = parseRescueBlock();
                lit.rescues.add(rescue);
            }
            if (!accept(Type.END)) {
                return null;
            }
            lit.endToken = curToken;
            java.util.function.Predicate<goruby.ast.Node> inspect = n -> {
                if (!(n instanceof Assignment x)) {
                    return true;
                }
                if (x.left instanceof Identifier left) {
                    if (left.isConstant()) {
                        errors.add(new IllegalStateException("dynamic constant assignment"));
                    }
                } else if (x.left instanceof ExpressionList left) {
                    for (Expression expr : left) {
                        if (expr instanceof Identifier ident && ident.isConstant()) {
                            errors.add(new IllegalStateException("dynamic constant assignment"));
                        }
                    }
                }
                return true;
            };
            goruby.ast.Asts.inspect(lit.body, inspect);
            return lit;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseParameters
    List<FunctionParameter> parseParameters(Type startToken, Type endToken) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseParameters");
        }
        try {
            boolean hasDelimiters = false;
            if (peekTokenIs(startToken)) {
                hasDelimiters = true;
                accept(startToken);
            }

            List<FunctionParameter> identifiers = new ArrayList<>();

            if (!hasDelimiters && peekTokenIs(endToken)) {
                peekError(Type.NEWLINE, Type.SEMICOLON);
                return null;
            }

            if (hasDelimiters && peekTokenIs(endToken)) {
                accept(endToken);
                return identifiers;
            }

            if (!hasDelimiters && peekTokenOneOf(Type.NEWLINE, Type.SEMICOLON)) {
                return identifiers;
            }

            if (peekTokenIs(Type.ASTERISK)) {
                accept(Type.ASTERISK);
            }
            if (peekTokenOneOf(Type.CAPTURE, Type.AND)) {
                acceptOneOf(Type.CAPTURE, Type.AND);
                return identifiers;
            }
            accept(Type.IDENT);

            Identifier firstName = new Identifier();
            firstName.token = curToken;
            firstName.value = curToken.literal();
            FunctionParameter first = new FunctionParameter();
            first.name = firstName;
            if (peekTokenIs(Type.ASSIGN)) {
                consume(Type.ASSIGN);
                first.default_ = parseExpression(Parsers.precAssignment);
            }
            identifiers.add(first);

            while (peekTokenIs(Type.COMMA)) {
                accept(Type.COMMA);
                if (peekTokenIs(Type.ASTERISK)) {
                    accept(Type.ASTERISK);
                }
                if (peekTokenOneOf(Type.CAPTURE, Type.AND)) {
                    acceptOneOf(Type.CAPTURE, Type.AND);
                    return identifiers;
                }
                accept(Type.IDENT);
                Identifier name = new Identifier();
                name.token = curToken;
                name.value = curToken.literal();
                FunctionParameter ident = new FunctionParameter();
                ident.name = name;
                if (peekTokenIs(Type.ASSIGN)) {
                    consume(Type.ASSIGN);
                    ident.default_ = parseExpression(Parsers.precPrefix);
                }
                identifiers.add(ident);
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
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseBlockStatement
    BlockStatement parseBlockStatement(Type... t) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseBlockStatement");
        }
        try {
            Type[] terminatorTokens = new Type[t.length + 1];
            terminatorTokens[0] = Type.END;
            System.arraycopy(t, 0, terminatorTokens, 1, t.length);
            BlockStatement block = new BlockStatement();
            block.token = curToken;
            block.statements = new ArrayList<>();

            while (!peekTokenOneOf(terminatorTokens)) {
                if (peekTokenIs(Type.EOF)) {
                    peekError(Type.EOF);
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
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseMethodCall
    Expression parseMethodCall(Expression context) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseMethodCall");
        }
        try {
            ContextCallExpression contextCallExpression = new ContextCallExpression();
            contextCallExpression.token = curToken;
            contextCallExpression.context = context;

            nextToken();

            if (!currentTokenOneOf(Type.IDENT, Type.CLASS) && !curToken.type().isOperator()) {
                expectError(Type.IDENT, Type.CLASS);
                return null;
            }

            Identifier function = new Identifier();
            function.token = curToken;
            function.value = curToken.literal();
            contextCallExpression.function = function;

            if (peekTokenOneOf(Type.SEMICOLON, Type.NEWLINE, Type.EOF, Type.DOT, Type.SCOPE)) {
                contextCallExpression.arguments = new ArrayList<>();
                return contextCallExpression;
            }

            if (peekTokenIs(Type.LPAREN)) {
                accept(Type.LPAREN);
                nextToken();
                contextCallExpression.arguments = parseExpressionList(Type.RPAREN);
                if (peekTokenOneOf(Type.LBRACE, Type.DO)) {
                    acceptOneOf(Type.LBRACE, Type.DO);
                    contextCallExpression.block = (BlockExpression) parseBlock();
                }
                return contextCallExpression;
            }

            if (peekTokenOneOf(typesNotPossibleInCallArgs())) {
                return contextCallExpression;
            }

            nextToken();

            contextCallExpression.arguments = parseCallArguments(Type.LBRACE, Type.DO);
            if (currentTokenOneOf(Type.LBRACE, Type.DO)) {
                contextCallExpression.block = (BlockExpression) parseBlock();
            }
            return contextCallExpression;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    /** append(tokensNotPossibleInCallArgs, token.RBRACE) */
    private static Type[] typesNotPossibleInCallArgs() {
        List<Type> types = new ArrayList<>(Parsers.tokensNotPossibleInCallArgs);
        types.add(Type.RBRACE);
        return types.toArray(new Type[0]);
    }

    // go: parser.parser.parseContextCallExpression
    Expression parseContextCallExpression(Expression context) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseContextCallExpression");
        }
        try {
            ContextCallExpression contextCallExpression = new ContextCallExpression();
            contextCallExpression.token = curToken;
            contextCallExpression.context = context;
            if (context instanceof Self && !currentTokenOneOf(Type.DOT, Type.SCOPE)) {
                expectError(Type.DOT, Type.SCOPE);
                return null;
            }
            if (currentTokenOneOf(Type.DOT, Type.SCOPE)) {
                nextToken();
            }

            if (!currentTokenOneOf(Type.IDENT, Type.CLASS)) {
                expectError(Type.IDENT, Type.CLASS);
                return null;
            }

            Expression function = parseIdentifier();
            Identifier ident = (Identifier) function;
            contextCallExpression.function = ident;

            if (peekTokenOneOf(Type.SEMICOLON, Type.NEWLINE, Type.DOT, Type.SCOPE)) {
                contextCallExpression.arguments = new ArrayList<>();
                return contextCallExpression;
            }

            if (peekTokenIs(Type.LPAREN)) {
                accept(Type.LPAREN);
                nextToken();
                contextCallExpression.arguments = parseExpressionList(Type.RPAREN);
                if (peekTokenOneOf(Type.LBRACE, Type.DO)) {
                    acceptOneOf(Type.LBRACE, Type.DO);
                    contextCallExpression.block = (BlockExpression) parseBlock();
                }
                return contextCallExpression;
            }

            if (peekTokenOneOf(typesNotPossibleInCallArgs())) {
                return contextCallExpression;
            }

            nextToken();
            contextCallExpression.arguments = parseCallArguments(Type.LBRACE, Type.DO);
            if (currentTokenOneOf(Type.LBRACE, Type.DO)) {
                contextCallExpression.block = (BlockExpression) parseBlock();
            }
            return contextCallExpression;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseCallArgument
    Expression parseCallArgument(Expression function) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseCallArgument");
        }
        try {
            if (!(function instanceof Identifier ident)) {
                // method call on any other object
                return parseContextCallExpression(function);
            }
            ContextCallExpression exp = new ContextCallExpression();
            exp.token = ident.token;
            exp.function = ident;
            if (currentTokenOneOf(Type.LBRACE, Type.DO)) {
                exp.block = (BlockExpression) parseBlock();
                return exp;
            }

            exp.arguments = parseExpressionList(Type.SEMICOLON, Type.NEWLINE, Type.SCOPE);
            if (peekTokenOneOf(Type.LBRACE, Type.DO)) {
                acceptOneOf(Type.LBRACE, Type.DO);
                exp.block = (BlockExpression) parseBlock();
            }
            return exp;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseCallBlock
    Expression parseCallBlock(Expression function) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseCallBlock");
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
            String got = function == null ? "<nil>" : "*ast." + function.getClass().getSimpleName();
            errors.add(new IllegalStateException(
                    "could not parse call expression: expected identifier, got token '" + got + "'"));
            return null;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseCallExpressionWithParens
    Expression parseCallExpressionWithParens(Expression function) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseCallExpressionWithParens");
        }
        try {
            if (!(function instanceof Identifier ident)) {
                String got = function == null ? "<nil>" : "*ast." + function.getClass().getSimpleName();
                errors.add(new IllegalStateException(
                        "could not parse call expression: expected identifier, got token '" + got + "'"));
                return null;
            }
            ContextCallExpression exp = new ContextCallExpression();
            exp.token = curToken;
            exp.function = ident;
            nextToken();
            exp.arguments = parseExpressionList(Type.RPAREN);
            if (peekTokenOneOf(Type.LBRACE, Type.DO)) {
                acceptOneOf(Type.LBRACE, Type.DO);
                exp.block = (BlockExpression) parseBlock();
            }
            return exp;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseCallArguments
    List<Expression> parseCallArguments(Type... end) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseCallArguments");
        }
        try {
            List<Expression> list = new ArrayList<>();
            if (currentTokenOneOf(end)) {
                return list;
            }

            list.add(parseExpression(Parsers.precAssignment));

            while (peekTokenIs(Type.COMMA)) {
                consume(Type.COMMA);
                list.add(parseExpression(Parsers.precAssignment));
            }

            if (peekTokenOneOf(end)) {
                acceptOneOf(end);
            }

            return list;
        } finally {
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.parseExpressionList
    List<Expression> parseExpressionList(Type... end) {
        boolean traced = trace;
        if (traced) {
            Parsers.trace(this, "parseExpressionList");
        }
        try {
            List<Expression> list = new ArrayList<>();
            if (currentTokenOneOf(end)) {
                return list;
            }

            Expression next = parseExpression(Parsers.precIfUnless);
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
            if (traced) {
                Parsers.un(this);
            }
        }
    }

    // go: parser.parser.peekPrecedence
    int peekPrecedence() {
        return Parsers.precedenceForToken(peekToken.type());
    }

    // go: parser.parser.curPrecedence
    int curPrecedence() {
        return Parsers.precedenceForToken(curToken.type());
    }

    // go: parser.parser.currentTokenOneOf
    boolean currentTokenOneOf(Type... types) {
        for (Type typ : types) {
            if (curToken.type().equals(typ)) {
                return true;
            }
        }
        return false;
    }

    // go: parser.parser.currentTokenIs
    boolean currentTokenIs(Type t) {
        return curToken.type().equals(t);
    }

    // go: parser.parser.peekTokenOneOf
    boolean peekTokenOneOf(Type... types) {
        for (Type typ : types) {
            if (peekToken.type().equals(typ)) {
                return true;
            }
        }
        return false;
    }

    // go: parser.parser.peekTokenIs
    boolean peekTokenIs(Type t) {
        return peekToken.type().equals(t);
    }

    // go: parser.parser.accept
    boolean accept(Type t) {
        if (peekTokenIs(t)) {
            nextToken();
            return true;
        }

        peekError(t);
        return false;
    }

    // go: parser.parser.acceptOneOf
    boolean acceptOneOf(Type... t) {
        if (peekTokenOneOf(t)) {
            nextToken();
            return true;
        }

        peekError(t);
        return false;
    }

    // go: parser.parser.consume
    boolean consume(Type t) {
        boolean isRightToken = accept(t);
        if (isRightToken) {
            nextToken();
        }
        return isRightToken;
    }
}
