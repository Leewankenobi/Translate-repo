package parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.junit.jupiter.api.DynamicContainer.dynamicContainer;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import ast.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import token.TokenPackage;

class ParserTest {

    // ---- helpers from the Go test files ----

    // go: parser.parseMode
    static int parseMode = ParserPackage.PARSE_COMMENTS;

    /**
     * Go's TestMain reads the flag {@code -parser.mode}; here it is the system property
     * {@code parser.mode}. Resolved on first use by parseSource/parseExpression.
     */
    // go: parser.TestMain
    static void TestMain() {
        String mode = System.getProperty("parser.mode", "ParseComments");
        if (!ParserPackage.parseModes.containsKey(mode)) {
            // Go prints the message and exits with status 1
            throw new IllegalStateException("Unknown parse mode " + mode);
        }
        parseMode = ParserPackage.parseModes.get(mode);
    }

    // go: parser.infix
    record infix(Object left, String operator, Object right) {}

    /** Result of Go's {@code (*ast.Program, *Errors)}. */
    record Parsed(Program program, Errors err) {}

    /** Result of Go's {@code (ast.Expression, *Errors)}. */
    record ParsedExpr(Expression expr, Errors err) {}

    // go: parser.parseSource
    static Parsed parseSource(String src, int... modes) {
        TestMain();
        int mode = parseMode;
        for (int m : modes) {
            mode = mode | m;
        }
        Program prog = null;
        Errors parserErrors = null;
        try {
            prog = ParserPackage.parseFile(new go.token.FileSet(), "", src, mode);
        } catch (Errors e) {
            parserErrors = e;
        }
        return new Parsed(prog, parserErrors);
    }

    // go: parser.parseExpression
    static ParsedExpr parseExpression(String src, int... modes) {
        TestMain();
        int mode = parseMode;
        for (int m : modes) {
            mode = mode | m;
        }
        Expression expr = null;
        Errors parserErrors = null;
        try {
            expr = ParserPackage.parseExprFrom(new go.token.FileSet(), "", src, mode);
        } catch (Errors e) {
            parserErrors = e;
        }
        return new ParsedExpr(expr, parserErrors);
    }

    // go: parser.compareFirstParserError
    static void compareFirstParserError(Throwable expected, Throwable actual) {
        if (expected == null && actual == null) {
            return;
        }
        Errors parserErrors = actual instanceof Errors e ? e : null;
        boolean ok = actual instanceof Errors || actual == null;
        if (parserErrors == null && expected == null) {
            return;
        }
        if (!ok) {
            fail("Unexpected parser error: " + actual.getClass().getSimpleName());
        }
        if (expected == null && parserErrors != null) {
            fail("Expected no error, got " + errorString(parserErrors));
        }
        assertNotNull(parserErrors, "expected an error but there was none");
        Throwable firstErr = parserErrors.errors.get(0);
        String err = errorString(firstErr);
        int firstSpace = err.indexOf(" ");
        err = err.substring(firstSpace + 1);
        if (!err.equals(errorString(expected))) {
            fail("Expected first parser error to equal " + errorString(expected) + ", got " + errorString(firstErr));
        }
    }

    // go: parser.checkParserErrors
    // (the Go stack printing option, never used by these tests, is not translated)
    static void checkParserErrors(Throwable err) {
        if (err == null) {
            return;
        }
        Errors parserErrors = err instanceof Errors e ? e : null;
        if (parserErrors == null) {
            return;
        }
        StringBuilder sb = new StringBuilder("parser has " + parserErrors.errors.size() + " errors");
        for (Throwable e : parserErrors.errors) {
            sb.append('\n').append(errorString(e));
        }
        fail(sb.toString());
    }

    // go: parser.testExpression
    static boolean testExpression(Expression exp, Object expected) {
        if (expected instanceof infix inf) {
            return testInfixExpression(exp, inf.left(), inf.operator(), inf.right());
        }
        return testLiteralExpression(exp, expected);
    }

    // go: parser.testInfixExpression
    static boolean testInfixExpression(Expression exp, Object left, String operator, Object right) {
        if (!(exp instanceof InfixExpression opExp)) {
            fail("exp is not ast.OperatorExpression. got=" + typeName(exp));
            return false;
        }

        if (!testLiteralExpression(opExp.left, left)) {
            return false;
        }

        if (!opExp.operator.equals(operator)) {
            fail("exp.Operator is not '" + operator + "'. got=\"" + opExp.operator + "\"");
            return false;
        }

        if (!testLiteralExpression(opExp.right, right)) {
            return false;
        }

        return true;
    }

    // go: parser.testLiteralExpression
    @SuppressWarnings("unchecked")
    static boolean testLiteralExpression(Expression exp, Object expected) {
        if (expected instanceof Integer v) {
            return testIntegerLiteral(exp, v.longValue());
        }
        if (expected instanceof Long v) {
            return testIntegerLiteral(exp, v);
        }
        if (expected instanceof String v) {
            if (v.startsWith(":")) {
                return testSymbol(exp, v.substring(1));
            }
            return testIdentifier(exp, v);
        }
        if (expected instanceof Boolean v) {
            return testBooleanLiteral(exp, v);
        }
        if (expected instanceof Map<?, ?> v) {
            return testHashLiteral(exp, (Map<String, String>) v);
        }
        if (expected instanceof List<?> v) {
            return testArrayLiteral(exp, (List<String>) v);
        }
        if (expected == null) {
            return true;
        }
        fail("type of expression not handled. got=" + typeName(exp));
        return false;
    }

    // go: parser.testStringLiteral
    static boolean testStringLiteral(Expression sl, String value) {
        if (!(sl instanceof StringLiteral str)) {
            fail("expression not *ast.StringLiteral. got=" + typeName(sl));
            return false;
        }

        if (!str.value.equals(value)) {
            fail("str.Value not " + value + ". got=" + str.value);
            return false;
        }

        if (!str.tokenLiteral().equals(value)) {
            fail("integer.TokenLiteral not " + value + ". got=" + str.tokenLiteral());
            return false;
        }

        return true;
    }

    // go: parser.testIntegerLiteral
    static boolean testIntegerLiteral(Expression il, long value) {
        if (il instanceof PrefixExpression prefix) {
            if (!(prefix.right instanceof IntegerLiteral)) {
                fail("expression not *ast.IntegerLiteral. got=" + typeName(il));
                return false;
            }
            if (!(prefix.operator.contains("+") || prefix.operator.contains("-"))) {
                fail("unsupported prefix: \"" + prefix.operator + "\"");
                return false;
            }
            String prefixedInt = prefix.operator + prefix.right.string();
            long i;
            try {
                i = Long.parseLong(prefixedInt);
            } catch (NumberFormatException e) {
                fail("could not parse prefix: " + e.getMessage());
                return false;
            }
            IntegerLiteral parsed = new IntegerLiteral();
            parsed.value = i;
            il = parsed;
        }
        if (!(il instanceof IntegerLiteral integ)) {
            fail("expression not *ast.IntegerLiteral. got=" + typeName(il));
            return false;
        }

        if (integ.value != value) {
            fail("integer.Value not " + value + ". got=" + integ.value);
            return false;
        }

        if (!integ.tokenLiteral().equals(Long.toString(value))) {
            fail("integer.TokenLiteral not " + value + ". got=" + integ.tokenLiteral());
            return false;
        }

        return true;
    }

    // go: parser.testGlobal
    static boolean testGlobal(Expression exp, String value) {
        if (!(exp instanceof Global global)) {
            fail("exp not *ast.Identifier. got=" + typeName(exp));
            return false;
        }

        if (!global.value.equals(value)) {
            fail("global.Value not " + value + ". got=" + global.value);
            return false;
        }

        if (!global.tokenLiteral().equals(value)) {
            fail("global.TokenLiteral not " + value + ". got=" + global.tokenLiteral());
            return false;
        }

        return true;
    }

    // go: parser.testSymbol
    static boolean testSymbol(Expression exp, String value) {
        if (!(exp instanceof SymbolLiteral symbol)) {
            fail("exp not *ast.SymbolLiteral. got=" + typeName(exp));
            return false;
        }

        if (!symbol.value.string().equals(value)) {
            fail("symbol.Value not " + value + ". got=" + symbol.value.string());
            return false;
        }

        return true;
    }

    // go: parser.testIdentifier
    static boolean testIdentifier(Expression exp, String value) {
        if (!(exp instanceof Identifier ident)) {
            fail("exp not *ast.Identifier. got=" + typeName(exp));
            return false;
        }

        if (!ident.value.equals(value)) {
            fail("ident.Value not " + value + ". got=" + ident.value);
            return false;
        }

        if (!ident.tokenLiteral().equals(value)) {
            fail("ident.TokenLiteral not " + value + ". got=" + ident.tokenLiteral());
            return false;
        }

        return true;
    }

    // go: parser.testBooleanLiteral
    static boolean testBooleanLiteral(Expression exp, boolean value) {
        if (!(exp instanceof Boolean_ bo)) {
            fail("exp not *ast.Boolean. got=" + typeName(exp));
            return false;
        }

        if (bo.value != value) {
            fail("bo.Value not " + value + ". got=" + bo.value);
            return false;
        }

        if (!bo.tokenLiteral().equals(Boolean.toString(value))) {
            fail("bo.TokenLiteral not " + value + ". got=" + bo.tokenLiteral());
            return false;
        }

        return true;
    }

    // go: parser.testArrayLiteral
    static boolean testArrayLiteral(Expression expr, List<String> value) {
        if (!(expr instanceof ArrayLiteral array)) {
            fail("expr not *ast.ArrayLiteral. got=" + typeName(expr));
            return false;
        }

        if (len(array.elements) != len(value)) {
            fail("len(array.Elements) not " + len(value) + ". got=" + len(array.elements));
        }

        List<String> arr = new ArrayList<>();
        for (Expression v : orEmpty(array.elements)) {
            arr.add(v.string());
        }
        if (!arr.equals(value)) {
            // Go only logs here (t.Logf) and returns false: the test is not failed
            log("Expected array to equal " + value + " got " + arr);
            return false;
        }
        return true;
    }

    // go: parser.testHashLiteral
    static boolean testHashLiteral(Expression expr, Map<String, String> value) {
        if (!(expr instanceof HashLiteral hash)) {
            fail("expr not *ast.HashLiteral. got=" + typeName(expr));
            return false;
        }
        Map<String, String> hashMap = new HashMap<>();
        if (hash.map != null) {
            for (Map.Entry<Expression, Expression> e : hash.map.entrySet()) {
                hashMap.put(e.getKey().string(), e.getValue().string());
            }
        }

        if (!hashMap.equals(value)) {
            // Go only logs here (t.Logf) and returns false: the test is not failed
            log("Expected hash to equal " + value + " got " + hashMap);
            return false;
        }
        return true;
    }

    // ---- small Java-side helpers (no Go counterpart) ----

    /** Go {@code len(s)} of a possibly nil slice. */
    static int len(List<?> l) {
        return l == null ? 0 : l.size();
    }

    /** Go {@code range} over a possibly nil slice. */
    static <T> List<T> orEmpty(List<T> l) {
        return l == null ? List.of() : l;
    }

    /** Go {@code reflect.TypeOf} (nil interface gives null). */
    static Class<?> typeOf(Object o) {
        return o == null ? null : o.getClass();
    }

    /** Go {@code %T} for messages. */
    static String typeName(Object o) {
        return o == null ? "<nil>" : o.getClass().getSimpleName();
    }

    /** Go {@code t.Logf} without failing the test. */
    static void log(String msg) {
        System.out.println(msg);
    }

    /** Go {@code err.Error()} for the error values the parser produces. */
    static String errorString(Throwable t) {
        if (t instanceof Errors e) {
            return e.error();
        }
        if (t instanceof unexpectedTokenError u) {
            return u.error();
        }
        if (t.getMessage() == null && t.getCause() != null) {
            return errorString(t.getCause());
        }
        return t.getMessage();
    }

    /** Go {@code errors.Wrap(err, msg)} from github.com/pkg/errors. */
    static Throwable wrap(Throwable err, String msg) {
        return new RuntimeException(msg, err);
    }

    /** Go {@code errors.Cause(err)} from github.com/pkg/errors: the innermost cause. */
    static Throwable cause(Throwable err) {
        while (err.getCause() != null) {
            err = err.getCause();
        }
        return err;
    }

    /** Go {@code reflect.DeepEqual} on two plain errors: same type, same message, equal causes. */
    static boolean errorsDeepEqual(Throwable a, Throwable b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null || a.getClass() != b.getClass()) {
            return false;
        }
        if (!java.util.Objects.equals(a.getMessage(), b.getMessage())) {
            return false;
        }
        return errorsDeepEqual(a.getCause(), b.getCause());
    }

    static unexpectedTokenError unexpectedToken(int actualToken, Integer... expectedTokens) {
        unexpectedTokenError err = new unexpectedTokenError();
        err.expectedTokens = List.of(expectedTokens);
        err.actualToken = actualToken;
        return err;
    }

    /** The checks every Go test repeats: exactly one statement, and it is an expression statement. */
    static ExpressionStatement singleExprStmt(Program program) {
        assertEquals(1, len(program.statements), "program.Statements does not contain 1 statements");
        return firstExprStmt(program);
    }

    /** {@code program.Statements[0].(*ast.ExpressionStatement)}. */
    static ExpressionStatement firstExprStmt(Program program) {
        return assertInstanceOf(
            ExpressionStatement.class,
            program.statements.get(0),
            "program.Statements[0] is not ast.ExpressionStatement");
    }

    static ContextCallExpression singleCall(String input) {
        Parsed r = parseSource(input);
        checkParserErrors(r.err());
        ExpressionStatement stmt = singleExprStmt(r.program());
        return assertInstanceOf(
            ContextCallExpression.class, stmt.expression, "stmt.Expression is not ast.ContextCallExpression");
    }

    // AST literal builders

    static <T> List<T> list(T... items) {
        return new ArrayList<>(Arrays.asList(items));
    }

    static Identifier ident(String value) {
        Identifier i = new Identifier();
        i.value = value;
        return i;
    }

    static FunctionParameter param(String name) {
        FunctionParameter p = new FunctionParameter();
        p.name = ident(name);
        return p;
    }

    static BlockCapture blockCapture(String name) {
        BlockCapture b = new BlockCapture();
        b.name = ident(name);
        return b;
    }

    static ExpressionStatement exprStmt(Expression e) {
        ExpressionStatement s = new ExpressionStatement();
        s.expression = e;
        return s;
    }

    static BlockStatement block(Statement... stmts) {
        BlockStatement b = new BlockStatement();
        b.statements = list(stmts);
        return b;
    }

    // ---- tests ----

    // go: parser.TestBlockCapture
    @org.junit.jupiter.api.Order(5)
    @TestFactory
    Stream<DynamicTest> TestBlockCapture() {
        record Case(String desc, String input, Supplier<Expression> result, Throwable err) {}
        Case[] tests = {
            new Case(
                "block capture in func params as only argument",
                "def foo &block; end",
                () -> {
                    FunctionLiteral f = new FunctionLiteral();
                    f.name = ident("foo");
                    f.capturedBlock = blockCapture("block");
                    return f;
                },
                null),
            new Case(
                "block capture in func params as last arguments",
                "def foo x, y, &block; end",
                () -> {
                    FunctionLiteral f = new FunctionLiteral();
                    f.name = ident("foo");
                    f.parameters = list(param("x"), param("y"));
                    f.capturedBlock = blockCapture("block");
                    return f;
                },
                null),
            new Case(
                "block capture in func params not last arguments",
                "def foo x, &block, y; end",
                () -> null,
                unexpectedToken(TokenPackage.COMMA, TokenPackage.NEWLINE, TokenPackage.SEMICOLON)),
            new Case(
                "block capture in func params on integer",
                "def foo &2; end",
                () -> null,
                unexpectedToken(TokenPackage.INT, TokenPackage.IDENT)),
            new Case(
                "block capture only statement in func body",
                String.join("\n", "", "\t\t\tdef foo", "\t\t\t\t&block", "\t\t\tend"),
                () -> {
                    FunctionLiteral f = new FunctionLiteral();
                    f.name = ident("foo");
                    f.parameters = new ArrayList<>();
                    f.body = block(exprStmt(blockCapture("block")));
                    return f;
                },
                null),
            new Case(
                "block capture as arg on call in func body",
                String.join("\n", "", "\t\t\tdef foo", "\t\t\t\teach &block", "\t\t\tend"),
                () -> {
                    ContextCallExpression call = new ContextCallExpression();
                    call.function = ident("each");
                    call.arguments = list(blockCapture("block"));
                    FunctionLiteral f = new FunctionLiteral();
                    f.name = ident("foo");
                    f.parameters = new ArrayList<>();
                    f.body = block(exprStmt(call));
                    return f;
                },
                null),
        };

        return Arrays.stream(tests).map(tt -> dynamicTest(tt.desc(), () -> {
            ParsedExpr r = parseExpression(tt.input());
            compareFirstParserError(tt.err(), r.err());

            Expression want = tt.result().get();
            assertTrue(
                AstPackage.equal(r.expr(), want),
                () -> "Expected AST node to equal " + want + ", got " + r.expr());
        }));
    }

    // go: parser.TestAssignment
    @org.junit.jupiter.api.Order(6)
    @TestFactory
    Stream<DynamicTest> TestAssignment() {
        record Case(String name, String input, Class<?> leftType, Class<?> rightType) {}
        Case[] tests = {
            new Case("hash index assignment", "x[:foo] = 3", IndexExpression.class, IntegerLiteral.class),
            new Case("instance varibale", "@x = 3", InstanceVariable.class, IntegerLiteral.class),
            new Case("local varibale", "x = 3", Identifier.class, IntegerLiteral.class),
            new Case("method call with block on rhs", "x = foo { |x| }", Identifier.class, ContextCallExpression.class),
        };

        return Arrays.stream(tests).map(tt -> dynamicTest(tt.name(), () -> {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = singleExprStmt(r.program());

            Assignment assign = assertInstanceOf(Assignment.class, stmt.expression);

            assertEquals(tt.leftType(), typeOf(assign.left), "assign.Left has the wrong type");
            assertEquals(tt.rightType(), typeOf(assign.right), "assign.Right has the wrong type");
        }));
    }

    // go: parser.TestAssignmentOperator
    @org.junit.jupiter.api.Order(7)
    @TestFactory
    Stream<DynamicTest> TestAssignmentOperator() {
        record Case(String name, String input, Class<?> leftType, String rightOperator) {}
        Case[] tests = {
            new Case("-=", "x -= 3", Identifier.class, "-"),
        };

        return Arrays.stream(tests).map(tt -> dynamicTest(tt.name(), () -> {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = singleExprStmt(r.program());

            Assignment assign = assertInstanceOf(Assignment.class, stmt.expression);

            assertEquals(tt.leftType(), typeOf(assign.left), "assign.Left has the wrong type");

            InfixExpression infix = assertInstanceOf(InfixExpression.class, assign.right);
            assertEquals(tt.rightOperator(), infix.operator, "right assign infix operator");
        }));
    }

    // go: parser.TestVariableExpression
    @org.junit.jupiter.api.Order(8)
    @TestFactory
    Stream<DynamicNode> TestVariableExpression() {
        record Valid(String input, String expectedIdentifier, String expectedValue) {}
        record Const(String desc, String input, Throwable err) {}

        Valid[] valid = {
            new Valid("x = 5;", "x", "5"),
            new Valid("x = 5_0;", "x", "50"),
            new Valid("y = true;", "y", "true"),
            new Valid("foobar = y;", "foobar", "y"),
            new Valid("foobar = (12 + 2 * bar) - x;", "foobar", "((12 + (2 * bar)) - x)"),
        };
        Const[] consts = {
            new Const("single const assign", String.join("\n", "", "\t\t\t\tdef foo", "\t\t\t\t\tTen = 10", "\t\t\t\tend"), new RuntimeException("dynamic constant assignment")),
            new Const("const assign as multiassign", String.join("\n", "", "\t\t\t\tdef foo", "\t\t\t\t\tx, Ten = 10, 20", "\t\t\t\tend"), new RuntimeException("dynamic constant assignment")),
        };

        return Stream.<DynamicNode>of(
            dynamicTest("valid variable expressions", () -> {
                for (Valid tt : valid) {
                    Parsed r = parseSource(tt.input());
                    checkParserErrors(r.err());

                    ExpressionStatement stmt = singleExprStmt(r.program());

                    Assignment variable = assertInstanceOf(Assignment.class, stmt.expression);

                    if (!testIdentifier(variable.left, tt.expectedIdentifier())) {
                        return;
                    }

                    String val = variable.right.string();

                    assertEquals(tt.expectedValue(), val, "variable value");
                }
            }),
            dynamicContainer(
                "const assignment within function",
                Arrays.stream(consts).map(tt -> dynamicTest(tt.desc(), () -> {
                    ParsedExpr r = parseExpression(tt.input());
                    Errors errs = r.err();

                    assertNotNull(errs, "Expected error, got nil");

                    List<Throwable> errors = errs.errors;
                    assertEquals(1, len(errors), "Exected one error");

                    assertTrue(
                        errorsDeepEqual(errors.get(0), tt.err()),
                        () -> "Expected error to equal " + errorString(tt.err()) + " got " + errorString(errors.get(0)));
                }))));
    }

    // go: parser.TestWhileExpression
    @org.junit.jupiter.api.Order(9)
    @TestFactory
    Stream<DynamicTest> TestWhileExpression() {
        record Case(String name, String input) {}
        Case[] tests = {
            new Case("with explicit do", String.join("\n", "", "\t\t\twhile x < y do", "\t\t\t\tx += x", "\t\t\tend")),
            new Case("without explicit do", String.join("\n", "", "\t\t\twhile x < y", "\t\t\t\tx += x", "\t\t\tend")),
        };

        return Arrays.stream(tests).map(tt -> dynamicTest(tt.name(), () -> {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = singleExprStmt(r.program());

            assertInstanceOf(LoopExpression.class, stmt.expression, "stmt.Expression is not LoopExpression");
        }));
    }

    // go: parser.TestGlobalAssignment
    @org.junit.jupiter.api.Order(10)
    @Test
    void TestGlobalAssignment() {
        String input = "$foo = 3";

        Parsed r = parseSource(input);
        checkParserErrors(r.err());

        ExpressionStatement stmt = singleExprStmt(r.program());

        Assignment variable = assertInstanceOf(Assignment.class, stmt.expression);

        String expectedGlobal = "$foo";

        if (!testGlobal(variable.left, expectedGlobal)) {
            return;
        }

        String val = variable.right.string();

        String expectedValue = "3";

        assertEquals(expectedValue, val, "variable value");
    }

    // go: parser.TestParseMultiAssignment
    @org.junit.jupiter.api.Order(11)
    @TestFactory
    Stream<DynamicTest> TestParseMultiAssignment() {
        record Case(String input, List<String> variables, List<String> values) {}
        Case[] tests = {
            new Case("x, y, z = 3, 4, 5;", List.of("x", "y", "z"), List.of("3", "4", "5")),
            new Case("x, y = 3, 4;", List.of("x", "y"), List.of("3", "4")),
            new Case("x, y, z = 3, 4;", List.of("x", "y", "z"), List.of("3", "4")),
            new Case("x, y, z = 3;", List.of("x", "y", "z"), List.of("3")),
            new Case("x[0], @y, $z, A = 3, 4, 5, 6;", List.of("(x[0])", "@y", "$z", "A"), List.of("3", "4", "5", "6")),
        };

        return Arrays.stream(tests).map(tt -> dynamicTest(tt.input(), () -> {
            ParsedExpr r = parseExpression(tt.input());
            checkParserErrors(r.err());

            Assignment assign = assertInstanceOf(Assignment.class, r.expr());

            ExpressionList left = assertInstanceOf(ExpressionList.class, assign.left);

            List<String> actualVars = new ArrayList<>();
            for (Expression v : left) {
                actualVars.add(v.string());
            }

            assertEquals(tt.variables(), actualVars, "variable identifiers");

            assertEquals(String.join(", ", tt.values()), assign.right.string(), "variable values");
        }));
    }

    // go: parser.TestInstanceVariable
    @org.junit.jupiter.api.Order(12)
    @Test
    void TestInstanceVariable() {
        String input = "@foo";

        Parsed r = parseSource(input);
        checkParserErrors(r.err());

        ExpressionStatement stmt = singleExprStmt(r.program());
        InstanceVariable instVar = assertInstanceOf(InstanceVariable.class, stmt.expression);

        testLiteralExpression(instVar.name, "foo");
    }

    // go: parser.TestExceptionHandling
    @org.junit.jupiter.api.Order(13)
    @Test
    void TestExceptionHandling() {
        record Rescue(List<String> classes, String exception, String body) {}
        record Case(String input, String body, List<Rescue> rescues) {}
        Case[] tests = {
            new Case(String.join("\n", "", "begin", "end", ""), "", null),
            new Case(String.join("\n", "", "begin", "\t2", "end", ""), "2", null),
            new Case(String.join("\n", "", "begin", "\t2", "rescue", "\t3", "end", ""), "2", List.of(new Rescue(null, "", "3"))),
            new Case(String.join("\n", "", "begin", "\t2", "rescue Error", "\t3", "end", ""), "2", List.of(new Rescue(List.of("Error"), "", "3"))),
            new Case(String.join("\n", "", "begin", "\t2", "rescue Error, StandardError", "\t3", "end", ""), "2", List.of(new Rescue(List.of("Error", "StandardError"), "", "3"))),
            new Case(String.join("\n", "", "begin", "\t2", "rescue => e", "\t3", "end", ""), "2", List.of(new Rescue(null, "e", "3"))),
            new Case(String.join("\n", "", "begin", "\t2", "rescue Error => e", "\t3", "end", ""), "2", List.of(new Rescue(List.of("Error"), "e", "3"))),
        };

        for (Case tt : tests) {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = singleExprStmt(r.program());
            ExceptionHandlingBlock begin = assertInstanceOf(ExceptionHandlingBlock.class, stmt.expression);

            String body = begin.tryBody.string();
            assertEquals(tt.body(), body, "TryBody");

            assertEquals(len(tt.rescues()), len(begin.rescues), "number of rescue blocks");

            List<Rescue> rescues = null;
            for (RescueBlock rb : orEmpty(begin.rescues)) {
                String reBody = rb.body.string();
                List<String> classes = null;
                for (Identifier ec : orEmpty(rb.exceptionClasses)) {
                    if (classes == null) {
                        classes = new ArrayList<>();
                    }
                    classes.add(ec.string());
                }
                String exception = "";
                if (rb.exception != null) {
                    exception = rb.exception.string();
                }
                if (rescues == null) {
                    rescues = new ArrayList<>();
                }
                rescues.add(new Rescue(classes, exception, reBody));
            }

            assertEquals(tt.rescues(), rescues, "rescues");
        }
    }

    // go: parser.TestReturnStatements
    @org.junit.jupiter.api.Order(14)
    @Test
    void TestReturnStatements() {
        record Case(String input, Object expectedValue) {}
        Case[] tests = {
            new Case("return 5;", 5),
            new Case("return true;", true),
            new Case("return foobar;", "foobar"),
            new Case("return 3, 5, 8;", List.of("3", "5", "8")),
        };

        for (Case tt : tests) {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            Program program = r.program();
            assertEquals(1, len(program.statements), "program.Statements does not contain 1 statements");

            Statement stmt = program.statements.get(0);
            ReturnStatement returnStmt = assertInstanceOf(ReturnStatement.class, stmt, "stmt not *ast.returnStatement");
            assertEquals("return", returnStmt.tokenLiteral(), "returnStmt.TokenLiteral");
            if (!testLiteralExpression(returnStmt.returnValue, tt.expectedValue())) {
                fail("return value does not match");
            }
        }
    }

    // go: parser.TestParseComment
    @org.junit.jupiter.api.Order(15)
    @TestFactory
    Stream<DynamicTest> TestParseComment() {
        record Case(String input, String commentValue) {}
        Case[] lineComments = {
            new Case("# a comment\n", " a comment"),
            new Case("# a comment", " a comment"),
            new Case("# a comment;", " a comment;"),
        };
        Case[] inlineComments = {
            new Case("foo # a comment\n", " a comment"),
            new Case("foo # a comment", " a comment"),
            new Case("foo # a comment;", " a comment;"),
        };

        return Stream.of(
            dynamicTest("line comment newline", () -> {
                for (Case tt : lineComments) {
                    Parsed r = parseSource(tt.input());
                    checkParserErrors(r.err());

                    Program program = r.program();
                    assertEquals(1, len(program.statements), "program has not enough statements");

                    Comment comment = assertInstanceOf(Comment.class, program.statements.get(0));

                    assertEquals(tt.commentValue(), comment.value, "comment value");
                }
            }),
            dynamicTest("inline comment", () -> {
                for (Case tt : inlineComments) {
                    Parsed r = parseSource(tt.input());
                    checkParserErrors(r.err());

                    Program program = r.program();
                    assertEquals(2, len(program.statements), "program has not enough statements");

                    Comment comment = assertInstanceOf(Comment.class, program.statements.get(1));

                    assertEquals(tt.commentValue(), comment.value, "comment value");
                }
            }));
    }

    // go: parser.TestIdentifierExpression
    @org.junit.jupiter.api.Order(16)
    @TestFactory
    Stream<DynamicTest> TestIdentifierExpression() {
        return Stream.of(
            dynamicTest("local variable", () -> {
                String input = "foobar;";

                Parsed r = parseSource(input);
                checkParserErrors(r.err());

                ExpressionStatement stmt = singleExprStmt(r.program());

                Identifier ident = assertInstanceOf(Identifier.class, stmt.expression);
                assertEquals("foobar", ident.value, "ident.Value");
                assertEquals("foobar", ident.tokenLiteral(), "ident.TokenLiteral");
            }),
            dynamicTest("constant", () -> {
                String input = "Foobar;";

                Parsed r = parseSource(input);
                checkParserErrors(r.err());

                ExpressionStatement stmt = singleExprStmt(r.program());

                Identifier ident = assertInstanceOf(Identifier.class, stmt.expression);
                assertEquals("Foobar", ident.value, "ident.Value");
                assertEquals("Foobar", ident.tokenLiteral(), "ident.TokenLiteral");
            }));
    }

    // go: parser.TestGlobalExpression
    @org.junit.jupiter.api.Order(17)
    @Test
    void TestGlobalExpression() {
        String input = "$foobar;";

        Parsed r = parseSource(input);
        checkParserErrors(r.err());

        ExpressionStatement stmt = singleExprStmt(r.program());

        Global global = assertInstanceOf(Global.class, stmt.expression);
        assertEquals("$foobar", global.value, "global.Value");
        assertEquals("$foobar", global.tokenLiteral(), "global.TokenLiteral");
    }

    // go: parser.TestScopedIdentifierExpression
    @org.junit.jupiter.api.Order(18)
    @Test
    void TestScopedIdentifierExpression() {
        String input = "A::B";

        Parsed r = parseSource(input);
        checkParserErrors(r.err());

        ExpressionStatement stmt = singleExprStmt(r.program());

        assertInstanceOf(ScopedIdentifier.class, stmt.expression);
    }

    // go: parser.TestSelfExpression
    @org.junit.jupiter.api.Order(19)
    @Test
    void TestSelfExpression() {
        String input = "self;";

        Parsed r = parseSource(input);
        checkParserErrors(r.err());

        ExpressionStatement stmt = singleExprStmt(r.program());

        assertInstanceOf(Self.class, stmt.expression);
    }

    // go: parser.TestKeyword__FILE__
    @org.junit.jupiter.api.Order(20)
    @TestFactory
    Stream<DynamicTest> TestKeyword__FILE__() {
        return Stream.of(
            dynamicTest("keyword found", () -> {
                String input = "__FILE__;";

                // Go: err is checked with checkParserErrors; here a failed parse throws
                Program program = ParserPackage.parseFile(new go.token.FileSet(), "a_filename.rb", input, 0);

                ExpressionStatement stmt = singleExprStmt(program);

                Keyword__FILE__ file = assertInstanceOf(Keyword__FILE__.class, stmt.expression);

                String expected = "a_filename.rb";

                assertEquals(expected, file.filename, "filename");
            }),
            dynamicTest("assignment to keyword", () -> {
                String input = "__FILE__ = 42;";

                Parsed r = parseSource(input);
                Errors err = r.err();

                String expected = "1:9: Can't assign to __FILE__";

                assertNotNull(err, "expected parser errors, got nil");
                List<Throwable> parserErrors = err.errors;
                assertEquals(1, len(parserErrors), "Expected one error");

                assertEquals(expected, errorString(parserErrors.get(0)), "error");
            }));
    }

    // go: parser.TestYieldExpression
    @org.junit.jupiter.api.Order(21)
    @Test
    void TestYieldExpression() {
        record Case(String input, String expectedIdent, List<String> expectedArgs) {}
        Case[] tests = {
            new Case("yield;", "", List.of()),
            new Case("yield 1, 2 + 3;", "", List.of("1", "(2 + 3)")),
            new Case("yield(1, 2 + 3);", "", List.of("1", "(2 + 3)")),
        };

        for (Case tt : tests) {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = singleExprStmt(r.program());

            YieldExpression yield = assertInstanceOf(YieldExpression.class, stmt.expression);

            assertEquals(len(tt.expectedArgs()), len(yield.arguments), "number of arguments");

            List<String> actualArgs = new ArrayList<>();
            for (Expression arg : orEmpty(yield.arguments)) {
                actualArgs.add(arg.string());
            }

            assertEquals(tt.expectedArgs(), actualArgs, "arguments");
        }
    }

    // go: parser.TestIntegerLiteralExpression
    @org.junit.jupiter.api.Order(22)
    @Test
    void TestIntegerLiteralExpression() {
        String input = "5;";

        Parsed r = parseSource(input);
        checkParserErrors(r.err());

        ExpressionStatement stmt = singleExprStmt(r.program());

        IntegerLiteral literal = assertInstanceOf(IntegerLiteral.class, stmt.expression);
        assertEquals(5, literal.value, "expression.Value");
        assertEquals("5", literal.tokenLiteral(), "expression.TokenLiteral");
    }

    // go: parser.TestParsingPrefixExpressions
    @org.junit.jupiter.api.Order(23)
    @Test
    void TestParsingPrefixExpressions() {
        record Case(String input, String operator, Object value) {}
        Case[] prefixTests = {
            new Case("!5;", "!", 5),
            new Case("-15;", "-", 15),
            new Case("!foobar;", "!", "foobar"),
            new Case("-foobar;", "-", "foobar"),
            new Case("!true;", "!", true),
            new Case("!false;", "!", false),
        };

        for (Case tt : prefixTests) {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = singleExprStmt(r.program());

            PrefixExpression exp = assertInstanceOf(PrefixExpression.class, stmt.expression);
            assertEquals(tt.operator(), exp.operator, "exp.Operator");
            if (!testLiteralExpression(exp.right, tt.value())) {
                return;
            }
        }
    }

    // go: parser.TestParsingInfixExpressions
    @org.junit.jupiter.api.Order(24)
    @TestFactory
    Stream<DynamicTest> TestParsingInfixExpressions() {
        record Case(String input, Object leftValue, String operator, Object rightValue) {}
        Case[] infixTests = {
            new Case("5 + 5;", 5, "+", 5),
            new Case("5 - 5;", 5, "-", 5),
            new Case("5 * 5;", 5, "*", 5),
            new Case("5 / 5;", 5, "/", 5),
            new Case("5 % 5;", 5, "%", 5),
            new Case("5 > 5;", 5, ">", 5),
            new Case("5 < 5;", 5, "<", 5),
            new Case("5 >= 5;", 5, ">=", 5),
            new Case("5 <= 5;", 5, "<=", 5),
            new Case("5 == 5;", 5, "==", 5),
            new Case("5 != 5;", 5, "!=", 5),
            new Case("5 <=> 5;", 5, "<=>", 5),
            new Case("foobar + barfoo;", "foobar", "+", "barfoo"),
            new Case("foobar - barfoo;", "foobar", "-", "barfoo"),
            new Case("foobar * barfoo;", "foobar", "*", "barfoo"),
            new Case("foobar / barfoo;", "foobar", "/", "barfoo"),
            new Case("foobar > barfoo;", "foobar", ">", "barfoo"),
            new Case("foobar < barfoo;", "foobar", "<", "barfoo"),
            new Case("foobar == barfoo;", "foobar", "==", "barfoo"),
            new Case("foobar <=> barfoo;", "foobar", "<=>", "barfoo"),
            new Case("foobar != barfoo;", "foobar", "!=", "barfoo"),
            new Case("true == true", true, "==", true),
            new Case("true != false", true, "!=", false),
            new Case("false == false", false, "==", false),
            new Case("false || false", false, "||", false),
            new Case("false && false", false, "&&", false),
        };

        return Stream.of(
            dynamicTest("literal expressions", () -> {
                for (Case tt : infixTests) {
                    Parsed r = parseSource(tt.input());
                    checkParserErrors(r.err());

                    ExpressionStatement stmt = singleExprStmt(r.program());

                    if (!testInfixExpression(stmt.expression, tt.leftValue(), tt.operator(), tt.rightValue())) {
                        return;
                    }
                }
            }),
            dynamicTest("symbols expressions", () -> {
                String input = ":bar <=> 13";

                Parsed r = parseSource(input);
                checkParserErrors(r.err());

                ExpressionStatement stmt = singleExprStmt(r.program());

                assertInstanceOf(InfixExpression.class, stmt.expression);
            }),
            dynamicTest("call expression no args", () -> {
                String input = "foo.bar <=> 13";

                Parsed r = parseSource(input);
                checkParserErrors(r.err());

                ExpressionStatement stmt = singleExprStmt(r.program());

                assertInstanceOf(InfixExpression.class, stmt.expression);
            }),
            dynamicTest("call expression with one arg", () -> {
                String input = "foo.bar 3 <=> 13";

                Parsed r = parseSource(input);
                checkParserErrors(r.err());

                ExpressionStatement stmt = singleExprStmt(r.program());

                assertInstanceOf(ContextCallExpression.class, stmt.expression);
            }),
            dynamicTest("call expression with two args", () -> {
                String input = "foo.bar 3, 5 <=> 13";

                Parsed r = parseSource(input);
                checkParserErrors(r.err());

                ExpressionStatement stmt = singleExprStmt(r.program());

                assertInstanceOf(ContextCallExpression.class, stmt.expression);
            }),
            dynamicTest("complex infix with call expression with just a block", () -> {
                String input = "1 + 21 * 8 - 3 <=> foo { |x| x }";

                ParsedExpr r = parseExpression(input);
                checkParserErrors(r.err());

                assertInstanceOf(InfixExpression.class, r.expr());
            }),
            dynamicTest("easy infix with call expression with just a block", () -> {
                String input = "1 <=> foo { |x| x }";

                ParsedExpr r = parseExpression(input);
                checkParserErrors(r.err());

                assertInstanceOf(InfixExpression.class, r.expr());
            }));
    }

    // go: parser.TestOperatorPrecedenceParsing
    @org.junit.jupiter.api.Order(25)
    @TestFactory
    Stream<DynamicTest> TestOperatorPrecedenceParsing() {
        record Case(String input, String expected) {}
        Case[] tests = {
            new Case("-a * b", "((-a) * b)"),
            new Case("!-a", "(!(-a))"),
            new Case("a + b + c", "((a + b) + c)"),
            new Case("a + b - c", "((a + b) - c)"),
            new Case("a * b * c", "((a * b) * c)"),
            new Case("a * b / c", "((a * b) / c)"),
            new Case("a + b / c", "(a + (b / c))"),
            new Case("a + b * c + d / e - f", "(((a + (b * c)) + (d / e)) - f)"),
            new Case("3 + 4; -5 * 5", "(3 + 4)\n((-5) * 5)"),
            new Case("5 > 4 == 3 < 4", "((5 > 4) == (3 < 4))"),
            new Case("5 < 4 != 3 > 4", "((5 < 4) != (3 > 4))"),
            new Case("3 + 4 * 5 == 3 * 1 + 4 * 5", "((3 + (4 * 5)) == ((3 * 1) + (4 * 5)))"),
            new Case("3 + 4 * 5 == 3 * 1 + 4 * 5", "((3 + (4 * 5)) == ((3 * 1) + (4 * 5)))"),
            new Case("true | true", "(true | true)"),
            new Case("true & true", "(true & true)"),
            new Case("3 > 5 == false", "((3 > 5) == false)"),
            new Case("3 < 5 == true", "((3 < 5) == true)"),
            new Case("1 + (2 + 3) + 4", "((1 + (2 + 3)) + 4)"),
            new Case("(5 + 5) * 2", "((5 + 5) * 2)"),
            new Case("2 / (5 + 5)", "(2 / (5 + 5))"),
            new Case("(5 + 5) * 2 * (5 + 5)", "(((5 + 5) * 2) * (5 + 5))"),
            new Case("-(5 + 5)", "(-(5 + 5))"),
            new Case("!(true == true)", "(!(true == true))"),
            new Case("a + add(b * c) + d", "((a + add((b * c))) + d)"),
            new Case("add(a, b, 1, 2 * 3, 4 + 5, add(6, 7 * 8))", "add(a, b, 1, (2 * 3), (4 + 5), add(6, (7 * 8)))"),
            new Case("add(a + b + c * d / f + g)", "add((((a + b) + ((c * d) / f)) + g))"),
            new Case("add(a + b + c * d / f + g)", "add((((a + b) + ((c * d) / f)) + g))"),
            new Case("x = 12 * 3;", "x = (12 * 3)"),
            new Case("x = 3 + 4 * 3;", "x = (3 + (4 * 3))"),
            new Case("x = add(4) * 3;", "x = (add(4) * 3)"),
            new Case("add(x = add(4) * 3);", "add(x = (add(4) * 3))"),
            new Case("a = b = 0;", "a = (b = 0)"),
            new Case("a * [1, 2, 3, 4][b * c] * d", "((a * ([1, 2, 3, 4][(b * c)])) * d)"),
            new Case("add(a * b[2], b[1], 2 * [1, 2][1])", "add((a * (b[2])), (b[1]), (2 * ([1, 2][1])))"),
        };

        return Arrays.stream(tests).map(tt -> dynamicTest(tt.input(), () -> {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            String actual = r.program().string();
            assertEquals(tt.expected(), actual);
        }));
    }

    // go: parser.TestBlockExpression
    @org.junit.jupiter.api.Order(26)
    @Test
    void TestBlockExpression() {
        record Case(String input, List<Identifier> expectedArguments, String expectedBody) {}
        Case[] tests = {
            new Case("method { x }", null, "x"),
            new Case("method { |x| x }", list(ident("x")), "x"),
            new Case("method do; x; end", null, "x"),
            new Case(String.join("\n", "", "\t\t\tmethod do", "\t\t\t\tx", "\t\t\tend"), null, "x"),
            new Case("method do |x| x; end", list(ident("x")), "x"),
            new Case(String.join("\n", "method do |x|", "\t\t\t\tx", "\t\t\tend"), list(ident("x")), "x"),
        };

        for (Case tt : tests) {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = singleExprStmt(r.program());

            ContextCallExpression call = assertInstanceOf(ContextCallExpression.class, stmt.expression);

            BlockExpression block = call.block;
            assertNotNull(block, "Expected block not to be nil");

            assertEquals(len(tt.expectedArguments()), len(block.parameters), "number of parameters");

            int i = 0;
            for (FunctionParameter arg : orEmpty(block.parameters)) {
                Identifier expected = tt.expectedArguments().get(i);
                String expectedArg = expected.string();
                String actualArg = arg.string();

                assertEquals(expectedArg, actualArg, "block argument " + i);
                i++;
            }

            String body = block.body.string();
            String expectedBody = tt.expectedBody();
            assertEquals(expectedBody, body, "body");
        }
    }

    // go: parser.TestBooleanExpression
    @org.junit.jupiter.api.Order(27)
    @Test
    void TestBooleanExpression() {
        record Case(String input, boolean expectedBoolean) {}
        Case[] tests = {
            new Case("true;", true),
            new Case("false;", false),
        };

        for (Case tt : tests) {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = singleExprStmt(r.program());

            Boolean_ boolean_ = assertInstanceOf(Boolean_.class, stmt.expression);
            assertEquals(tt.expectedBoolean(), boolean_.value, "boolean.Value");
        }
    }

    // go: parser.TestNilExpression
    @org.junit.jupiter.api.Order(28)
    @Test
    void TestNilExpression() {
        String input = "nil;";

        Parsed r = parseSource(input);
        checkParserErrors(r.err());

        ExpressionStatement stmt = singleExprStmt(r.program());

        assertInstanceOf(Nil.class, stmt.expression);
    }

    // go: parser.TestConditionalExpression
    @org.junit.jupiter.api.Order(29)
    @TestFactory
    Stream<DynamicNode> TestConditionalExpression() {
        record OpCase(
            String input,
            String expectedConditionLeft,
            String expectedConditionOperator,
            String expectedConditionRight,
            String expectedConsequenceExpression) {}
        record CallCase(String input, String condContext, String condMethod, String condArg, String consequence) {}

        OpCase[] opTests = {
            new OpCase(String.join("\n", "if x < y", "\t\t\tx", "\t\t\tend"), "x", "<", "y", "x"),
            new OpCase(String.join("\n", "if x < y then", "\t\t\tx", "\t\t\tend"), "x", "<", "y", "x"),
            new OpCase(String.join("\n", "if x < y; x", "\t\t\tend"), "x", "<", "y", "x"),
            new OpCase(String.join("\n", "if x < y", "\t\t\tif x == 3", "\t\t\ty", "\t\t\tend", "\t\t\tx", "\t\t\tend"), "x", "<", "y", "if(x == 3) y endx"),
            new OpCase(String.join("\n", "if x < y", "\t\t\tx = Object x", "\t\t\tend"), "x", "<", "y", "x = (Object(x))"),
            new OpCase("x 3 if x < y", "x", "<", "y", "x(3)"),
            new OpCase("x.add 3 if x < y", "x", "<", "y", "x.add(3)"),
            new OpCase("yield 3 if x < y", "x", "<", "y", "yield 3"),
            new OpCase("yield self if x < y", "x", "<", "y", "yield self"),
            new OpCase(String.join("\n", "unless x < y", "\t\t\tx", "\t\t\tend"), "x", "<", "y", "x"),
            new OpCase(String.join("\n", "unless x < y then", "\t\t\tx", "\t\t\tend"), "x", "<", "y", "x"),
            new OpCase(String.join("\n", "unless x < y; x", "\t\t\tend"), "x", "<", "y", "x"),
            new OpCase(String.join("\n", "unless x < y", "\t\t\tif x == 3", "\t\t\ty", "\t\t\tend", "\t\t\tx", "\t\t\tend"), "x", "<", "y", "if(x == 3) y endx"),
            new OpCase(String.join("\n", "unless x < y", "\t\t\tx = Object x", "\t\t\tend"), "x", "<", "y", "x = (Object(x))"),
            new OpCase("x = 3 if x < y", "x", "<", "y", "x = 3"),
            new OpCase("@x = 3 if x < y", "x", "<", "y", "@x = 3"),
            new OpCase("x = 3 unless x < y", "x", "<", "y", "x = 3"),
            new OpCase("@x = 3 unless x < y", "x", "<", "y", "@x = 3"),
            new OpCase("x 3 unless x < y", "x", "<", "y", "x(3)"),
            new OpCase("x.add 3 unless x < y", "x", "<", "y", "x.add(3)"),
            new OpCase("yield 3 unless x < y", "x", "<", "y", "yield 3"),
            new OpCase("yield self unless x < y", "x", "<", "y", "yield self"),
        };
        CallCase[] callTests = {
            new CallCase(String.join("\n", "unless x.exist? :y", "\t\t\tx", "\t\t\tend"), "x", "exist?", "y", "x"),
            new CallCase(String.join("\n", "unless x.exist? :y", "\t\t\tx = Object x", "\t\t\tend"), "x", "exist?", "y", "x = Object x"),
            new CallCase(String.join("\n", "unless x.exist? :y", "\t\t\tx", "\t\t\tend"), "x", "exist?", "y", "x"),
            new CallCase(String.join("\n", "unless x.exist? :y", "\t\t\tx = Object x", "\t\t\tend"), "x", "exist?", "y", "x = Object x"),
        };

        return Stream.<DynamicNode>of(
            dynamicContainer(
                "with operator expression",
                Arrays.stream(opTests).map(tt -> dynamicTest("expression " + tt.input(), () -> {
                    Parsed r = parseSource(tt.input());
                    checkParserErrors(r.err());

                    ExpressionStatement stmt = singleExprStmt(r.program());

                    ConditionalExpression exp = assertInstanceOf(ConditionalExpression.class, stmt.expression);

                    if (!testInfixExpression(
                        exp.condition,
                        tt.expectedConditionLeft(),
                        tt.expectedConditionOperator(),
                        tt.expectedConditionRight())) {
                        return;
                    }

                    String consequenceBody = "";
                    for (Statement s : orEmpty(exp.consequence.statements)) {
                        ExpressionStatement consequence =
                            assertInstanceOf(ExpressionStatement.class, s, "Statements[0] is not ast.ExpressionStatement");

                        consequenceBody += consequence.expression.string();
                    }

                    assertEquals(tt.expectedConsequenceExpression(), consequenceBody, "consequence");

                    assertNull(exp.alternative, "exp.Alternative.Statements was not nil");
                }))),
            dynamicTest("with method call expression", () -> {
                for (CallCase tt : callTests) {
                    Parsed r = parseSource(tt.input());
                    checkParserErrors(r.err());

                    ExpressionStatement stmt = singleExprStmt(r.program());

                    ConditionalExpression exp = assertInstanceOf(ConditionalExpression.class, stmt.expression);

                    ContextCallExpression call = assertInstanceOf(ContextCallExpression.class, exp.condition);

                    // The Go test only logs the following three mismatches (t.Logf without Fail).
                    if (!call.function.string().equals(tt.condMethod())) {
                        log("Expected condition call method to equal " + tt.condMethod() + ", got " + call.function.string());
                    }

                    List<String> args = new ArrayList<>();
                    for (Expression a : orEmpty(call.arguments)) {
                        args.add(a.string());
                    }
                    if (!String.join(" ", args).equals(tt.condArg())) {
                        log("Expected condition call args to equal " + tt.condArg() + ", got " + String.join(" ", args));
                    }

                    if (!call.context.string().equals(tt.condContext())) {
                        log("Expected condition call context to equal " + tt.condContext() + ", got " + call.context.string());
                    }

                    String consequenceBody = "";
                    for (Statement s : orEmpty(exp.consequence.statements)) {
                        ExpressionStatement consequence =
                            assertInstanceOf(ExpressionStatement.class, s, "Statements[0] is not ast.ExpressionStatement");

                        consequenceBody += consequence.expression.string();
                    }

                    if (!consequenceBody.equals(tt.consequence())) {
                        log("Expected consequence to equal " + tt.consequence() + ", got " + consequenceBody);
                    }

                    assertNull(exp.alternative, "exp.Alternative.Statements was not nil");
                }
            }));
    }

    // go: parser.TestConditionalExpressionWithAlternative
    @org.junit.jupiter.api.Order(30)
    @TestFactory
    Stream<DynamicTest> TestConditionalExpressionWithAlternative() {
        record Case(String name, String input, String[] condition, String consequence, String alternative) {}
        Case[] tests = {
            new Case("regular if else", String.join("\n", "", "\t\t\tif x < y", "\t\t\t\tx", "\t\t\telse", "\t\t\t\ty", "\t\t\tend"), new String[] {"x", "<", "y"}, "x", "y"),
            new Case("tenary if", "x < y ? x : y;", new String[] {"x", "<", "y"}, "x", "y"),
            new Case(
                "tenary if with symbol as consequence", "x < y ? :x : y;", new String[] {"x", "<", "y"}, ":x", "y"),
            new Case(
                "tenary if with symbol as alternative", "x < y ? x : :y;", new String[] {"x", "<", "y"}, "x", ":y"),
        };

        return Stream.concat(
            Arrays.stream(tests).map(tt -> dynamicTest(tt.name(), () -> {
                Parsed r = parseSource(tt.input());
                checkParserErrors(r.err());

                ExpressionStatement stmt = singleExprStmt(r.program());

                ConditionalExpression exp = assertInstanceOf(ConditionalExpression.class, stmt.expression);

                if (!testInfixExpression(exp.condition, tt.condition()[0], tt.condition()[1], tt.condition()[2])) {
                    return;
                }

                assertEquals(1, len(exp.consequence.statements), "consequence is not 1 statements");

                ExpressionStatement consequence = assertInstanceOf(
                    ExpressionStatement.class,
                    exp.consequence.statements.get(0),
                    "Statements[0] is not ast.ExpressionStatement");

                if (!testLiteralExpression(consequence.expression, tt.consequence())) {
                    return;
                }

                assertEquals(1, len(exp.alternative.statements), "exp.Alternative.Statements does not contain 1 statements");

                ExpressionStatement alternative = assertInstanceOf(
                    ExpressionStatement.class,
                    exp.alternative.statements.get(0),
                    "Statements[0] is not ast.ExpressionStatement");

                if (!testLiteralExpression(alternative.expression, tt.alternative())) {
                    return;
                }
            })),
            Stream.of(dynamicTest("tenary if with call as consequence", () -> {
                record Single(String input, String[] condition, String consequence, String alternative) {}
                Single tt = new Single("x < y ? x.foo : y;", new String[] {"x", "<", "y"}, "x.foo()", "y");
                Parsed r = parseSource(tt.input());
                checkParserErrors(r.err());

                ExpressionStatement stmt = singleExprStmt(r.program());

                ConditionalExpression exp = assertInstanceOf(ConditionalExpression.class, stmt.expression);

                if (!testInfixExpression(exp.condition, tt.condition()[0], tt.condition()[1], tt.condition()[2])) {
                    return;
                }

                assertEquals(1, len(exp.consequence.statements), "consequence is not 1 statements");

                ExpressionStatement consequence = assertInstanceOf(
                    ExpressionStatement.class,
                    exp.consequence.statements.get(0),
                    "Statements[0] is not ast.ExpressionStatement");

                assertEquals(tt.consequence(), consequence.string(), "consequence");

                assertEquals(1, len(exp.alternative.statements), "exp.Alternative.Statements does not contain 1 statements");

                ExpressionStatement alternative = assertInstanceOf(
                    ExpressionStatement.class,
                    exp.alternative.statements.get(0),
                    "Statements[0] is not ast.ExpressionStatement");

                if (!testLiteralExpression(alternative.expression, tt.alternative())) {
                    return;
                }
            })));
    }

    // go: parser.TestFunctionLiteralParsing
    @org.junit.jupiter.api.Order(31)
    @TestFactory
    Stream<DynamicTest> TestFunctionLiteralParsing() {
        record FuncParam(String name, Object defaultValue) {}
        record Case(
            String desc,
            String input,
            String receiver,
            String name,
            List<FuncParam> parameters,
            String bodyStatement) {}

        List<FuncParam> xy = List.of(new FuncParam("x", null), new FuncParam("y", null));
        Case[] tests = {
            new Case("with parens", String.join("\n", "def foo(x, y)", "\t\t\t  x + y", "          end"), "", "foo", xy, "(x + y)"),
            new Case("without parens", String.join("\n", "def bar x, y", "          x + y", "          end"), "", "bar", xy, "(x + y)"),
            new Case("without arguments", String.join("\n", "def qux", "          x + y", "          end"), "", "qux", List.of(), "(x + y)"),
            new Case("expression separator semicolon no arguments", "def qux; x + y; end", "", "qux", List.of(), "(x + y)"),
            new Case("expression separator semicolon two arguments", "def foo x, y; x + y; end", "", "foo", xy, "(x + y)"),
            new Case(
                "expression separator semicolon with parens and two arguments",
                "def foo(x, y); x + y; end",
                "",
                "foo",
                xy,
                "(x + y)"),
            new Case("upcase function name", String.join("\n", "def Qux", "          x + y", "          end", "          "), "", "Qux", List.of(), "(x + y)"),
            new Case(
                "two arguments with defaults without parens",
                String.join("\n", "def foo x = 2, y = 3", "          x + y", "          end", "          "),
                "",
                "foo",
                List.of(new FuncParam("x", 2), new FuncParam("y", 3)),
                "(x + y)"),
            new Case("operator as function name", String.join("\n", "def <=>", "          x + y", "          end", "          "), "", "<=>", List.of(), "(x + y)"),
            new Case("function on local variable context", String.join("\n", "def a.qux", "          x + y", "          end"), "a", "qux", List.of(), "(x + y)"),
            new Case("function on const context", String.join("\n", "def A.qux", "          x + y", "          end"), "A", "qux", List.of(), "(x + y)"),
            new Case("upcase function on const context", String.join("\n", "def A.Qux", "          x + y", "          end"), "A", "Qux", List.of(), "(x + y)"),
            new Case("function on self context", String.join("\n", "def self.qux", "          x + y", "          end"), "self", "qux", List.of(), "(x + y)"),
        };

        return Stream.concat(
            Arrays.stream(tests).map(tt -> dynamicTest(tt.desc(), () -> {
                Parsed r = parseSource(tt.input());
                checkParserErrors(r.err());

                ExpressionStatement stmt = singleExprStmt(r.program());

                FunctionLiteral function = assertInstanceOf(FunctionLiteral.class, stmt.expression);

                String receiver = "";
                if (function.receiver != null) {
                    receiver = function.receiver.value;
                }
                assertEquals(tt.receiver(), receiver, "function receiver");

                String functionName = function.name.value;
                assertEquals(tt.name(), functionName, "function name");

                assertEquals(len(tt.parameters()), len(function.parameters), "function literal parameters");

                int i = 0;
                for (FunctionParameter p : orEmpty(function.parameters)) {
                    testLiteralExpression(p.name, tt.parameters().get(i).name());
                    testLiteralExpression(p.default_, tt.parameters().get(i).defaultValue());
                    i++;
                }

                assertEquals(1, len(function.body.statements), "function.Body.Statements has not 1 statements");

                ExpressionStatement bodyStmt = assertInstanceOf(
                    ExpressionStatement.class,
                    function.body.statements.get(0),
                    "function body stmt is not ast.ExpressionStatement");

                String statement = bodyStmt.string();
                assertEquals(tt.bodyStatement(), statement, "body statement");
            })),
            Stream.of(dynamicTest("test function rescue block", () -> {
                String input = String.join("\n", "", "\t\t\tdef foo", "\t\t\t\t3", "\t\t\trescue Exception => e", "\t\t\t\tputs e", "\t\t\tend", "\t\t");

                Parsed r = parseSource(input);
                checkParserErrors(r.err());

                ExpressionStatement stmt = singleExprStmt(r.program());

                assertInstanceOf(FunctionLiteral.class, stmt.expression);
            })));
    }

    // go: parser.TestBlockExpressionParsing
    @org.junit.jupiter.api.Order(32)
    @TestFactory
    Stream<DynamicTest> TestBlockExpressionParsing() {
        record Case(String input, List<String> parameters, String bodyStatement) {}
        Case[] tests = {
            new Case(String.join("\n", "method do |x, y|", "          x + y", "          end"), List.of("x", "y"), "(x + y)"),
            new Case(String.join("\n", "method do", "          x + y", "          end"), List.of(), "(x + y)"),
            new Case("method do ; x + y; end", List.of(), "(x + y)"),
            new Case("method do |x, y|; x + y; end", List.of("x", "y"), "(x + y)"),
            new Case("method do |x, y|; x + y; end", List.of("x", "y"), "(x + y)"),
            new Case(String.join("\n", "method { |x, y|", "\t\t\t  x + y", "\t\t\t  }"), List.of("x", "y"), "(x + y)"),
            new Case(String.join("\n", "method {", "          x + y", "          }"), List.of(), "(x + y)"),
            new Case("method { x + y; }", List.of(), "(x + y)"),
            new Case("method { |x, y|; x + y; }", List.of("x", "y"), "(x + y)"),
            new Case("method { |x, y|; x + y; }", List.of("x", "y"), "(x + y)"),
            new Case("method { |x, y|; x.add y }", List.of("x", "y"), "x.add(y)"),
        };

        return Arrays.stream(tests).map(tt -> dynamicTest(tt.input(), () -> {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = singleExprStmt(r.program());

            ContextCallExpression call =
                assertInstanceOf(ContextCallExpression.class, stmt.expression, "stmt.Expression is not *ast.ContextCallExpression");

            BlockExpression block = call.block;

            assertNotNull(block, "Expected block not to be nil");

            assertEquals(len(tt.parameters()), len(block.parameters), "block literal parameters");

            int i = 0;
            for (FunctionParameter p : orEmpty(block.parameters)) {
                testLiteralExpression(p.name, tt.parameters().get(i));
                i++;
            }

            assertEquals(1, len(block.body.statements), "block.Body.Statements has not 1 statements");

            ExpressionStatement bodyStmt = assertInstanceOf(
                ExpressionStatement.class,
                block.body.statements.get(0),
                "block body stmt is not ast.ExpressionStatement");

            String statement = bodyStmt.string();
            assertEquals(tt.bodyStatement(), statement, "body statement");
        }));
    }

    // go: parser.TestFunctionParameterParsing
    @org.junit.jupiter.api.Order(33)
    @TestFactory
    Stream<DynamicTest> TestFunctionParameterParsing() {
        record FuncParam(String name, Object defaultValue) {}
        record Case(String desc, String input, List<FuncParam> expectedParams) {}
        Case[] tests = {
            new Case("no params with parens", "def fn(); end", List.of()),
            new Case("one param with parens", "def fn(x); end", List.of(new FuncParam("x", null))),
            new Case(
                "multiple params with parens",
                "def fn(x, y, z); end",
                List.of(new FuncParam("x", null), new FuncParam("y", null), new FuncParam("z", null))),
            new Case(
                "multiple params first two defaults with parens",
                "def fn(x = 3, y = 18, z); end",
                List.of(new FuncParam("x", 3), new FuncParam("y", 18), new FuncParam("z", null))),
            new Case(
                "multiple params middle default with parens",
                "def fn(x, y = 18, z); end",
                List.of(new FuncParam("x", null), new FuncParam("y", 18), new FuncParam("z", null))),
            new Case(
                "multiple params last default with parens",
                "def fn(x, y, z = 1); end",
                List.of(new FuncParam("x", null), new FuncParam("y", null), new FuncParam("z", 1))),
            new Case(
                "multiple params last array splat with parens",
                "def fn(x, y, *z); end",
                List.of(new FuncParam("x", null), new FuncParam("y", null), new FuncParam("z", null))),
            new Case("one param array splat with parens", "def fn(*x); end", List.of(new FuncParam("x", null))),
            new Case(
                "multiple params last block capture with parens",
                "def fn(x, y, &z); end",
                List.of(new FuncParam("x", null), new FuncParam("y", null))),
            new Case("one param block capture with parens", "def fn(&x); end", List.of()),
        };

        return Arrays.stream(tests).map(tt -> dynamicTest(tt.desc(), () -> {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = firstExprStmt(r.program());
            FunctionLiteral function = assertInstanceOf(FunctionLiteral.class, stmt.expression);

            assertEquals(len(tt.expectedParams()), len(function.parameters), "length parameters");

            int i = 0;
            for (FuncParam ident : tt.expectedParams()) {
                testLiteralExpression(function.parameters.get(i).name, ident.name());
                testLiteralExpression(function.parameters.get(i).default_, ident.defaultValue());
                i++;
            }
        }));
    }

    // go: parser.TestBlockParameterParsing
    @org.junit.jupiter.api.Order(34)
    @TestFactory
    Stream<DynamicTest> TestBlockParameterParsing() {
        record FuncParam(String name, Object defaultValue) {}
        record Case(String desc, String input, List<FuncParam> expectedParams) {}
        Case[] tests = {
            new Case("empty brace block", "method {}", List.of()),
            new Case("empty brace block params", "method { || }", List.of()),
            new Case("one brace block param", "method { |x| }", List.of(new FuncParam("x", null))),
            new Case(
                "multiple brace block params",
                "method { |x, y, z| }",
                List.of(new FuncParam("x", null), new FuncParam("y", null), new FuncParam("z", null))),
            new Case("empty do block", "method do; end", List.of()),
            new Case("empty do block params", "method do ||; end", List.of()),
            new Case("one do block param", "method do |x|; end", List.of(new FuncParam("x", null))),
            new Case(
                "multiple do block params",
                "method do |x, y, z|; end",
                List.of(new FuncParam("x", null), new FuncParam("y", null), new FuncParam("z", null))),
            new Case(
                "multiple brace block params with defaults",
                "method { |x = 3, y = 2, z| }",
                List.of(new FuncParam("x", 3), new FuncParam("y", 2), new FuncParam("z", null))),
            new Case(
                "multiple do block params starting defaults",
                "method do |x = 1, y = 8, z|; end",
                List.of(new FuncParam("x", 1), new FuncParam("y", 8), new FuncParam("z", null))),
            new Case(
                "multiple brace block params with middle default",
                "method { |x, y = 2, z| }",
                List.of(new FuncParam("x", null), new FuncParam("y", 2), new FuncParam("z", null))),
            new Case(
                "multiple do block params with middle default",
                "method do |x, y = 8, z|; end",
                List.of(new FuncParam("x", null), new FuncParam("y", 8), new FuncParam("z", null))),
            new Case(
                "multiple brace block params last defaults",
                "method { |x, y, z = 2| }",
                List.of(new FuncParam("x", null), new FuncParam("y", null), new FuncParam("z", 2))),
            new Case(
                "multiple do block params last defaults",
                "method do |x, y, z = 4|; end",
                List.of(new FuncParam("x", null), new FuncParam("y", null), new FuncParam("z", 4))),
        };

        return Arrays.stream(tests).map(tt -> dynamicTest(tt.desc(), () -> {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = firstExprStmt(r.program());
            ContextCallExpression call =
                assertInstanceOf(ContextCallExpression.class, stmt.expression, "stmt.Expression is not *ast.ContextCallExpression");

            BlockExpression block = call.block;

            assertNotNull(block, "Expected block not to be nil");

            assertEquals(len(tt.expectedParams()), len(block.parameters), "length parameters");

            int i = 0;
            for (FuncParam ident : tt.expectedParams()) {
                testLiteralExpression(block.parameters.get(i).name, ident.name());
                testLiteralExpression(block.parameters.get(i).default_, ident.defaultValue());
                i++;
            }
        }));
    }

    // go: parser.TestCallExpressionParsing
    @org.junit.jupiter.api.Order(35)
    // The four empty t.Run subtests at the end of the Go test check nothing and are not translated.
    @TestFactory
    Stream<DynamicTest> TestCallExpressionParsing() {
        record Case(
            String desc,
            String input,
            String context,
            String funcName,
            List<Object> arguments,
            boolean hasBlock,
            List<String> blockParams) {}
        List<Object> args = List.of(1, new infix(2, "*", 3), new infix(4, "+", 5));
        Case[] testCases = {
            new Case("with parens", "add(1, 2 * 3, 4 + 5);", "", "add", args, false, null),
            new Case("without parens", "add 1, 2 * 3, 4 + 5;", "", "add", args, false, null),
            new Case("with parens and brace block", "add(1, 2 * 3, 4 + 5) { |x| x };", "", "add", args, true, List.of("x")),
            new Case("with parens and do block", "add(1, 2 * 3, 4 + 5) do |x| x; end;", "", "add", args, true, List.of("x")),
            new Case("without parens with block", "add 1, 2 * 3, 4 + 5 { |x| x };", "", "add", args, true, List.of("x")),
            new Case("without parens without args with block", "add { |x| x };", "", "add", null, true, List.of("x")),
        };

        return Arrays.stream(testCases).map(tt -> dynamicTest(tt.desc(), () -> {
            ParsedExpr r = parseExpression(tt.input());
            checkParserErrors(r.err());

            ContextCallExpression call = assertInstanceOf(ContextCallExpression.class, r.expr());

            if (!testIdentifier(call.function, tt.funcName())) {
                return;
            }

            if (!tt.context().isEmpty() && !testIdentifier(call.context, tt.context())) {
                return;
            }

            assertEquals(len(tt.arguments()), len(call.arguments), "wrong length of arguments");

            int i = 0;
            for (Expression arg : orEmpty(call.arguments)) {
                log("argument " + (i + 1));
                testExpression(arg, tt.arguments().get(i));
                i++;
            }

            if (tt.hasBlock()) {
                assertNotNull(call.block, "Expected function block not to be nil");

                assertEquals(
                    len(tt.blockParams()), len(call.block.parameters), "wrong length of block parameters");

                int j = 0;
                for (FunctionParameter p : orEmpty(call.block.parameters)) {
                    String expected = tt.blockParams().get(j);
                    String actual = p.string();

                    assertEquals(expected, actual, "block param " + j);
                    j++;
                }
            }
        }));
    }

    // go: parser.TestCallExpressionParameterParsing
    @org.junit.jupiter.api.Order(36)
    @TestFactory
    Stream<DynamicTest> TestCallExpressionParameterParsing() {
        record Case(String input, String expectedIdent, List<String> expectedArgs) {}
        Case[] tests = {
            new Case("add();", "add", List.of()),
            new Case("add(1);", "add", List.of("1")),
            new Case("add(1, 2 * 3, 4 + 5);", "add", List.of("1", "(2 * 3)", "(4 + 5)")),
            new Case("add 1;", "add", List.of("1")),
            new Case("add \"foo\";", "add", List.of("foo")),
            new Case("add :foo;", "add", List.of(":foo")),
        };

        return Arrays.stream(tests).map(tt -> dynamicTest(tt.input(), () -> {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = firstExprStmt(r.program());
            ContextCallExpression exp =
                assertInstanceOf(ContextCallExpression.class, stmt.expression, "stmt.Expression is not ast.ContextCallExpression");

            if (!testIdentifier(exp.function, tt.expectedIdent())) {
                return;
            }

            assertEquals(len(tt.expectedArgs()), len(exp.arguments), "wrong number of arguments");

            int i = 0;
            for (String arg : tt.expectedArgs()) {
                assertEquals(arg, exp.arguments.get(i).string(), "argument " + i);
                i++;
            }
        }));
    }

    // go: parser.TestContextCallExpression
    @org.junit.jupiter.api.Order(37)
    @TestFactory
    Stream<DynamicTest> TestContextCallExpression() {
        return Stream.of(
            dynamicTest("context call with multiple args with parens", () -> {
                ContextCallExpression exp = singleCall("foo.add(1, 2 * 3, 4 + 5);");

                if (!testIdentifier(exp.context, "foo")) {
                    return;
                }

                if (!testIdentifier(exp.function, "add")) {
                    return;
                }

                assertEquals(3, len(exp.arguments), "wrong length of arguments");

                testLiteralExpression(exp.arguments.get(0), 1);
                testInfixExpression(exp.arguments.get(1), 2, "*", 3);
                testInfixExpression(exp.arguments.get(2), 4, "+", 5);
            }),
            dynamicTest("context call with multiple args with parens and block", () -> {
                ContextCallExpression exp = singleCall("foo.add(1, 2 * 3, 4 + 5) { |x|x.to_s };");

                if (!testIdentifier(exp.context, "foo")) {
                    return;
                }

                if (!testIdentifier(exp.function, "add")) {
                    return;
                }

                assertEquals(3, len(exp.arguments), "wrong length of arguments");

                testLiteralExpression(exp.arguments.get(0), 1);
                testInfixExpression(exp.arguments.get(1), 2, "*", 3);
                testInfixExpression(exp.arguments.get(2), 4, "+", 5);

                assertNotNull(exp.block, "Expected block not to be nil");
            }),
            dynamicTest("context call with multiple args no parens", () -> {
                ContextCallExpression exp = singleCall("foo.add 1, 2 * 3, 4 + 5;");

                if (!testIdentifier(exp.context, "foo")) {
                    return;
                }

                if (!testIdentifier(exp.function, "add")) {
                    return;
                }

                assertEquals(3, len(exp.arguments), "wrong length of arguments");

                testLiteralExpression(exp.arguments.get(0), 1);
                testInfixExpression(exp.arguments.get(1), 2, "*", 3);
                testInfixExpression(exp.arguments.get(2), 4, "+", 5);
            }),
            dynamicTest("context call with multiple args no parens with block", () -> {
                ContextCallExpression exp = singleCall("foo.add 1, 2 * 3, 4 + 5 { |x| x };");

                if (!testIdentifier(exp.context, "foo")) {
                    return;
                }

                if (!testIdentifier(exp.function, "add")) {
                    return;
                }

                assertEquals(3, len(exp.arguments), "wrong length of arguments");

                testLiteralExpression(exp.arguments.get(0), 1);
                testInfixExpression(exp.arguments.get(1), 2, "*", 3);
                testInfixExpression(exp.arguments.get(2), 4, "+", 5);

                assertNotNull(exp.block, "Expected block not to be nil");
            }),
            dynamicTest("context call with no args", () -> {
                ContextCallExpression exp = singleCall("foo.add;");

                if (!testIdentifier(exp.context, "foo")) {
                    return;
                }

                if (!testIdentifier(exp.function, "add")) {
                    return;
                }

                assertEquals(0, len(exp.arguments), "wrong length of arguments");
            }),
            dynamicTest("context call on self with no args", () -> {
                ContextCallExpression exp = singleCall("self.add;");

                assertInstanceOf(Self.class, exp.context, "exp.Context is not ast.Self");

                if (!testIdentifier(exp.function, "add")) {
                    return;
                }

                assertEquals(0, len(exp.arguments), "wrong length of arguments");
            }),
            dynamicTest("context call on self with no dot", () -> {
                String input = "self add;";

                Parsed r = parseSource(input);
                Errors err = r.err();

                assertNotNull(err, "Expected parser error, got nil");

                List<Throwable> errs = err.errors;
                Throwable cause = cause(errs.get(0));

                unexpectedTokenError unexpectErr =
                    assertInstanceOf(unexpectedTokenError.class, cause, "Expected err to be unexpectedTokenError");

                {
                    List<Integer> expected =
                        List.of(TokenPackage.NEWLINE, TokenPackage.SEMICOLON, TokenPackage.DOT, TokenPackage.EOF);
                    List<Integer> actual = unexpectErr.expectedTokens;
                    assertEquals(expected, actual, "expected tokens");
                }

                {
                    int expected = TokenPackage.IDENT;
                    int actual = unexpectErr.actualToken;
                    assertEquals(expected, actual, "actual token");
                }
            }),
            dynamicTest("context call on nonident with no dot", () -> {
                ContextCallExpression exp = singleCall("1 add;");

                if (!testIntegerLiteral(exp.context, 1)) {
                    return;
                }

                if (!testIdentifier(exp.function, "add")) {
                    return;
                }

                assertEquals(0, len(exp.arguments), "wrong length of arguments");
            }),
            dynamicTest("context call on nonident with dot", () -> {
                ContextCallExpression exp = singleCall("1.add");

                if (!testIntegerLiteral(exp.context, 1)) {
                    return;
                }

                if (!testIdentifier(exp.function, "add")) {
                    return;
                }

                assertEquals(0, len(exp.arguments), "wrong length of arguments");
            }),
            dynamicTest("context call on nonident with no dot multiargs", () -> {
                ContextCallExpression exp = singleCall("1 add 1");

                if (!testIntegerLiteral(exp.context, 1)) {
                    return;
                }

                if (!testIdentifier(exp.function, "add")) {
                    return;
                }

                assertEquals(1, len(exp.arguments), "wrong length of arguments");

                if (!testIntegerLiteral(exp.arguments.get(0), 1)) {
                    return;
                }
            }),
            dynamicTest("context call on ident with no dot", () -> {
                ContextCallExpression exp = singleCall("foo add;");

                if (!testIdentifier(exp.function, "foo")) {
                    return;
                }

                assertEquals(1, len(exp.arguments), "wrong length of arguments");

                if (!testIdentifier(exp.arguments.get(0), "add")) {
                    return;
                }
            }),
            dynamicTest("context call on const with no dot", () -> {
                ContextCallExpression exp = singleCall("Integer add;");

                if (!testIdentifier(exp.function, "Integer")) {
                    return;
                }

                assertEquals(1, len(exp.arguments), "wrong length of arguments");

                if (!testIdentifier(exp.arguments.get(0), "add")) {
                    return;
                }
            }),
            dynamicTest("context call on ident with no dot Const as arg", () -> {
                ContextCallExpression exp = singleCall("add Integer;");

                if (!testIdentifier(exp.function, "add")) {
                    return;
                }

                assertEquals(1, len(exp.arguments), "wrong length of arguments");

                if (!testIdentifier(exp.arguments.get(0), "Integer")) {
                    return;
                }
            }),
            dynamicTest("chained context call with dot without parens", () -> {
                ContextCallExpression exp = singleCall("foo.add.bar;");

                ContextCallExpression context = assertInstanceOf(
                    ContextCallExpression.class, exp.context, "expr.Context is not ast.ContextCallExpression");

                if (!testIdentifier(context.context, "foo")) {
                    return;
                }

                if (!testIdentifier(context.function, "add")) {
                    return;
                }

                assertEquals(0, len(context.arguments), "wrong length of arguments");

                if (!testIdentifier(exp.function, "bar")) {
                    return;
                }

                assertEquals(0, len(exp.arguments), "wrong length of arguments");
            }),
            dynamicTest("chained context call with dot without parens", () -> {
                ContextCallExpression exp = singleCall("1.add.bar;");

                ContextCallExpression context = assertInstanceOf(
                    ContextCallExpression.class, exp.context, "expr.Context is not ast.ContextCallExpression");

                if (!testIntegerLiteral(context.context, 1)) {
                    return;
                }

                if (!testIdentifier(context.function, "add")) {
                    return;
                }

                assertEquals(0, len(context.arguments), "wrong length of arguments");

                if (!testIdentifier(exp.function, "bar")) {
                    return;
                }

                assertEquals(0, len(exp.arguments), "wrong length of arguments");
            }),
            dynamicTest("chained context call with dot with parens", () -> {
                ContextCallExpression exp = singleCall("foo.add().bar();");

                ContextCallExpression context = assertInstanceOf(
                    ContextCallExpression.class, exp.context, "expr.Context is not ast.ContextCallExpression");

                if (!testIdentifier(context.function, "add")) {
                    return;
                }

                assertEquals(0, len(context.arguments), "wrong length of arguments");

                if (!testIdentifier(exp.function, "bar")) {
                    return;
                }

                assertEquals(0, len(exp.arguments), "wrong length of arguments");
            }),
            dynamicTest("scope as context call", () -> {
                ContextCallExpression exp = singleCall("foo.add::bar;");

                ContextCallExpression context = assertInstanceOf(
                    ContextCallExpression.class, exp.context, "expr.Context is not ast.ContextCallExpression");

                if (!testIdentifier(context.function, "add")) {
                    return;
                }

                assertEquals(0, len(context.arguments), "wrong length of arguments");

                if (!testIdentifier(exp.function, "bar")) {
                    return;
                }

                assertEquals(0, len(exp.arguments), "wrong length of arguments");
            }),
            dynamicTest("allow `class` as method name", () -> {
                ContextCallExpression expr = singleCall("foo.class;");

                if (!testIdentifier(expr.context, "foo")) {
                    return;
                }

                if (!testIdentifier(expr.function, "class")) {
                    return;
                }
            }),
            dynamicTest("allow operators as method name", () -> {
                ContextCallExpression expr = singleCall("foo.<=>;");

                if (!testIdentifier(expr.context, "foo")) {
                    return;
                }

                if (!testIdentifier(expr.function, "<=>")) {
                    return;
                }
            }));
    }

    // go: parser.TestStringLiteralExpression
    @org.junit.jupiter.api.Order(38)
    @Test
    void TestStringLiteralExpression() {
        String input = "\"hello world\";";

        Parsed r = parseSource(input);
        checkParserErrors(r.err());

        ExpressionStatement stmt = firstExprStmt(r.program());
        StringLiteral literal = assertInstanceOf(StringLiteral.class, stmt.expression);

        assertEquals("hello world", literal.value, "literal.Value");
    }

    // go: parser.TestSymbolExpression
    @org.junit.jupiter.api.Order(39)
    @Test
    void TestSymbolExpression() {
        record Case(String input, String value) {}
        Case[] tests = {
            new Case(":symbol;", "symbol"),
            new Case(":\"symbol\";", "symbol"),
            new Case(":'symbol';", "symbol"),
        };

        for (Case tt : tests) {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = firstExprStmt(r.program());
            SymbolLiteral literal = assertInstanceOf(SymbolLiteral.class, stmt.expression);

            assertEquals(tt.value(), literal.value.string(), "literal.Value");
        }
    }

    // go: parser.TestParsingArrayLiterals
    @org.junit.jupiter.api.Order(40)
    @Test
    void TestParsingArrayLiterals() {
        String input = "[1, 2 * 2, 3 + 3, {'foo'=>2}]";
        Parsed r = parseSource(input);
        checkParserErrors(r.err());
        Program program = r.program();

        assertEquals(1, len(program.statements), "Expected only one statement");

        ExpressionStatement stmt = firstExprStmt(program);
        ArrayLiteral array = assertInstanceOf(ArrayLiteral.class, stmt.expression);

        assertEquals(4, len(array.elements), "len(array.Elements)");
        testIntegerLiteral(array.elements.get(0), 1);
        testInfixExpression(array.elements.get(1), 2, "*", 2);
        testInfixExpression(array.elements.get(2), 3, "+", 3);
        testHashLiteral(array.elements.get(3), Map.of("foo", "2"));
    }

    // go: parser.TestParsingIndexExpressions
    @org.junit.jupiter.api.Order(41)
    @TestFactory
    Stream<DynamicNode> TestParsingIndexExpressions() {
        return Stream.<DynamicNode>of(
            dynamicTest("one arg as index", () -> {
                String input = "myArray[1 + 1]";
                Parsed r = parseSource(input);
                checkParserErrors(r.err());

                ExpressionStatement stmt = firstExprStmt(r.program());
                IndexExpression indexExp = assertInstanceOf(IndexExpression.class, stmt.expression);

                if (!testIdentifier(indexExp.left, "myArray")) {
                    return;
                }

                if (!testInfixExpression(indexExp.index, 1, "+", 1)) {
                    return;
                }
            }),
            dynamicContainer(
                "two args as index",
                Stream.of(
                    dynamicTest("integers", () -> {
                        String input = "myArray[1, 1]";
                        Parsed r = parseSource(input);
                        checkParserErrors(r.err());

                        ExpressionStatement stmt = firstExprStmt(r.program());
                        IndexExpression indexExp = assertInstanceOf(IndexExpression.class, stmt.expression);

                        if (!testIdentifier(indexExp.left, "myArray")) {
                            return;
                        }

                        if (!testIntegerLiteral(indexExp.index, 1)) {
                            return;
                        }

                        if (!testIntegerLiteral(indexExp.length, 1)) {
                            return;
                        }
                    }),
                    dynamicTest("method calls as index", () -> {
                        String input = "myArray[foo.bar, 1]";
                        Parsed r = parseSource(input);
                        checkParserErrors(r.err());

                        ExpressionStatement stmt = firstExprStmt(r.program());
                        IndexExpression indexExp = assertInstanceOf(IndexExpression.class, stmt.expression);

                        if (!testIdentifier(indexExp.left, "myArray")) {
                            return;
                        }

                        String index = indexExp.index.string();
                        assertEquals("foo.bar()", index, "index arg");

                        if (!testIntegerLiteral(indexExp.length, 1)) {
                            return;
                        }
                    }),
                    dynamicTest("method calls as length", () -> {
                        String input = "myArray[1, foo.bar]";
                        Parsed r = parseSource(input);
                        checkParserErrors(r.err());

                        ExpressionStatement stmt = firstExprStmt(r.program());
                        IndexExpression indexExp = assertInstanceOf(IndexExpression.class, stmt.expression);

                        if (!testIdentifier(indexExp.left, "myArray")) {
                            return;
                        }

                        if (!testIntegerLiteral(indexExp.index, 1)) {
                            return;
                        }

                        String length = indexExp.length.string();
                        assertEquals("foo.bar()", length, "length arg");
                    }))));
    }

    // go: parser.TestParsingModuleExpressions
    @org.junit.jupiter.api.Order(42)
    @Test
    void TestParsingModuleExpressions() {
        String input = "module A\n3\nend\n";

        Parsed r = parseSource(input);
        checkParserErrors(r.err());

        ExpressionStatement stmt = firstExprStmt(r.program());
        assertInstanceOf(ModuleExpression.class, stmt.expression);
    }

    // go: parser.TestParsingClassExpressions
    @org.junit.jupiter.api.Order(43)
    @TestFactory
    Stream<DynamicTest> TestParsingClassExpressions() {
        return Stream.of(
            dynamicTest("basic class", () -> {
                String input = "class A\n3\nend\n";

                Parsed r = parseSource(input);
                checkParserErrors(r.err());

                ExpressionStatement stmt = firstExprStmt(r.program());
                ClassExpression class_ = assertInstanceOf(ClassExpression.class, stmt.expression);

                String className = "A";
                assertEquals(className, class_.name.string(), "class name");
            }),
            dynamicTest("class with superclass", () -> {
                String input = "class A < B\n3\nend\n";

                Parsed r = parseSource(input);
                checkParserErrors(r.err());

                ExpressionStatement stmt = firstExprStmt(r.program());
                ClassExpression class_ = assertInstanceOf(ClassExpression.class, stmt.expression);

                String className = "A";
                assertEquals(className, class_.name.value, "class name");

                String superclassName = "B";
                assertEquals(superclassName, class_.superClass.value, "superclass name");
            }),
            dynamicTest("downcase class", () -> {
                assumeTrue(false, "evaluate error");
                String input = "class a\n3\nend\n";

                Parsed r = parseSource(input);
                checkParserErrors(r.err());
            }));
    }

    // go: parser.TestParseHash
    @org.junit.jupiter.api.Order(44)
    @Test
    void TestParseHash() {
        record Case(String input, Map<String, String> hashMap) {}
        Case[] tests = {
            new Case("{\"foo\" => 42}", Map.of("foo", "42")),
            new Case("{\"foo\" => 42, \"bar\" => \"baz\"}", Map.of("foo", "42", "bar", "baz")),
        };

        for (Case tt : tests) {
            Parsed r = parseSource(tt.input());
            checkParserErrors(r.err());

            ExpressionStatement stmt = assertInstanceOf(
                ExpressionStatement.class, r.program().statements.get(0), "Expected first statement to be *ast.ExpressionStatement");

            testHashLiteral(stmt.expression, tt.hashMap());
        }
    }

    // ---- error_test.go ----

    // go: parser.TestIsEOF
    @org.junit.jupiter.api.Order(1)
    @TestFactory
    Stream<DynamicTest> TestIsEOF() {
        return Stream.of(
            dynamicTest("Errors with unexpected token EOF", () -> {
                unexpectedTokenError err = unexpectedToken(TokenPackage.EOF, TokenPackage.IDENT);

                boolean isEOFErr = ParserPackage.isEOFError(ParserPackage.newErrors("", err));

                assertTrue(isEOFErr, () -> "Expected an EOF error, got " + typeName(err));
            }),
            dynamicTest("Errors with unexpected token not EOF", () -> {
                unexpectedTokenError err = unexpectedToken(TokenPackage.NEWLINE, TokenPackage.IDENT);

                boolean isEOFErr = ParserPackage.isEOFError(ParserPackage.newErrors("", err));

                assertTrue(!isEOFErr, () -> "Expected no EOF error, got " + typeName(err));
            }),
            dynamicTest("unexpected token EOF", () -> {
                unexpectedTokenError err = unexpectedToken(TokenPackage.EOF, TokenPackage.IDENT);

                boolean isEOFErr = ParserPackage.isEOFError(err);

                assertTrue(isEOFErr, () -> "Expected an EOF error, got " + typeName(err));
            }),
            dynamicTest("unexpected token not EOF", () -> {
                unexpectedTokenError err = unexpectedToken(TokenPackage.NEWLINE, TokenPackage.IDENT);

                boolean isEOFErr = ParserPackage.isEOFError(err);

                assertTrue(!isEOFErr, () -> "Expected no EOF error, got " + typeName(err));
            }),
            dynamicTest("unexpected token EOF wrapped error", () -> {
                unexpectedTokenError err = unexpectedToken(TokenPackage.EOF, TokenPackage.IDENT);
                Throwable wrapped = wrap(err, "some error");

                boolean isEOFErr = ParserPackage.isEOFError(wrapped);

                assertTrue(isEOFErr, () -> "Expected an EOF error, got " + typeName(wrapped));
            }),
            dynamicTest("unexpected token not EOF wrapped error", () -> {
                unexpectedTokenError err = unexpectedToken(TokenPackage.NEWLINE, TokenPackage.IDENT);
                Throwable wrapped = wrap(err, "some error");

                boolean isEOFErr = ParserPackage.isEOFError(wrapped);

                assertTrue(!isEOFErr, () -> "Expected no EOF error, got " + typeName(wrapped));
            }),
            dynamicTest("random error", () -> {
                Throwable err = new RuntimeException("some error");

                boolean isEOFErr = ParserPackage.isEOFError(err);

                assertTrue(!isEOFErr, () -> "Expected no EOF error, got " + typeName(err));
            }));
    }

    // go: parser.TestIsEOFInsteadOfNewline
    @org.junit.jupiter.api.Order(2)
    @TestFactory
    Stream<DynamicTest> TestIsEOFInsteadOfNewline() {
        return Stream.of(
            dynamicTest("Errors with unexpected token EOF, expected token NEWLINE", () -> {
                unexpectedTokenError err = unexpectedToken(TokenPackage.EOF, TokenPackage.NEWLINE);

                boolean isEOFNewlineErr = ParserPackage.isEOFInsteadOfNewlineError(ParserPackage.newErrors("", err));

                assertTrue(isEOFNewlineErr, () -> "Expected an EOF NEWLINE error, got " + typeName(err));
            }),
            dynamicTest("unexpected token EOF, expected token NEWLINE", () -> {
                unexpectedTokenError err = unexpectedToken(TokenPackage.EOF, TokenPackage.NEWLINE);

                boolean isEOFNewlineErr = ParserPackage.isEOFInsteadOfNewlineError(err);

                assertTrue(isEOFNewlineErr, () -> "Expected an EOF NEWLINE error, got " + typeName(err));
            }),
            dynamicTest("Errors with unexpected token not EOF", () -> {
                unexpectedTokenError err = unexpectedToken(TokenPackage.NEWLINE, TokenPackage.IDENT);

                boolean isEOFNewlineErr = ParserPackage.isEOFInsteadOfNewlineError(ParserPackage.newErrors("", err));

                assertTrue(!isEOFNewlineErr, () -> "Expected no EOF NEWLINE error, got " + typeName(err));
            }),
            dynamicTest("unexpected token not EOF", () -> {
                unexpectedTokenError err = unexpectedToken(TokenPackage.NEWLINE, TokenPackage.IDENT);

                boolean isEOFNewlineErr = ParserPackage.isEOFInsteadOfNewlineError(err);

                assertTrue(!isEOFNewlineErr, () -> "Expected no EOF NEWLINE error, got " + typeName(err));
            }),
            dynamicTest("unexpected token EOF expected NEWLINE wrapped error", () -> {
                unexpectedTokenError err = unexpectedToken(TokenPackage.EOF, TokenPackage.NEWLINE);
                Throwable wrapped = wrap(err, "some error");

                boolean isEOFNewlineErr = ParserPackage.isEOFInsteadOfNewlineError(wrapped);

                assertTrue(isEOFNewlineErr, () -> "Expected an EOF NEWLINE error, got " + typeName(wrapped));
            }),
            dynamicTest("unexpected token EOF expected not NEWLINE wrapped error", () -> {
                unexpectedTokenError err = unexpectedToken(TokenPackage.EOF, TokenPackage.IDENT);
                Throwable wrapped = wrap(err, "some error");

                boolean isEOFNewlineErr = ParserPackage.isEOFInsteadOfNewlineError(wrapped);

                assertTrue(!isEOFNewlineErr, () -> "Expected no EOF NEWLINE error, got " + typeName(wrapped));
            }),
            dynamicTest("unexpected token not EOF wrapped error", () -> {
                unexpectedTokenError err = unexpectedToken(TokenPackage.NEWLINE, TokenPackage.IDENT);
                Throwable wrapped = wrap(err, "some error");

                boolean isEOFNewlineErr = ParserPackage.isEOFInsteadOfNewlineError(wrapped);

                assertTrue(!isEOFNewlineErr, () -> "Expected no EOF NEWLINE error, got " + typeName(wrapped));
            }),
            dynamicTest("random error", () -> {
                Throwable err = new RuntimeException("some error");

                // the Go test calls IsEOFError here, not IsEOFInsteadOfNewlineError
                boolean isEOFErr = ParserPackage.isEOFError(err);

                assertTrue(!isEOFErr, () -> "Expected no EOF NEWLINE error, got " + typeName(err));
            }));
    }

    // ---- example_test.go ----

    // go: parser.ExampleParseFile
    @org.junit.jupiter.api.Order(3)
    @Test
    void ExampleParseFile() {
        go.token.FileSet fset = new go.token.FileSet(); // positions are relative to fset

        String src = String.join(
            "\n", "LANG = \"Ruby\"", "", "module Foo", "", "\tdef bar()", "\t\tputs \"Hello world\"", "\tend", "", "end");

        Program f = ParserPackage.parseFile(fset, "", src, ParserPackage.ALL_ERRORS);

        // Go prints with fmt.Println/Printf and compares stdout with the "// output:" comment
        StringBuilder out = new StringBuilder();

        // Print the statements from the programs AST
        for (Statement s : f.statements) {
            if (s instanceof ExpressionStatement exp) {
                out.append("*ast.").append(typeName(exp.expression)).append("\n");
            } else {
                out.append("*ast.").append(typeName(s)).append("\n");
            }
        }

        assertEquals("*ast.Assignment\n*ast.ModuleExpression", out.toString().strip());
    }

    // go: parser.ExampleParseExpr
    @org.junit.jupiter.api.Order(4)
    @Test
    void ExampleParseExpr() {
        String src = String.join("\n", "def bar()", "\tputs \"Hello world\"", "end");

        Expression expr = ParserPackage.parseExpr(src);

        StringBuilder out = new StringBuilder();
        out.append("*ast.").append(typeName(expr)).append("\n");

        assertEquals("*ast.FunctionLiteral", out.toString().strip());
    }
}
