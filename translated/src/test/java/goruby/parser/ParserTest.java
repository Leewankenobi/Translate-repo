package goruby.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import goruby.ast.ArrayLiteral;
import goruby.ast.Asts;
import goruby.ast.Assignment;
import goruby.ast.BlockCapture;
import goruby.ast.BlockExpression;
import goruby.ast.BlockStatement;
import goruby.ast.Boolean_;
import goruby.ast.ClassExpression;
import goruby.ast.Comment;
import goruby.ast.ConditionalExpression;
import goruby.ast.ContextCallExpression;
import goruby.ast.ExceptionHandlingBlock;
import goruby.ast.Expression;
import goruby.ast.ExpressionList;
import goruby.ast.ExpressionStatement;
import goruby.ast.FunctionLiteral;
import goruby.ast.FunctionParameter;
import goruby.ast.Global;
import goruby.ast.HashLiteral;
import goruby.ast.Identifier;
import goruby.ast.IndexExpression;
import goruby.ast.InfixExpression;
import goruby.ast.InstanceVariable;
import goruby.ast.IntegerLiteral;
import goruby.ast.Keyword__FILE__;
import goruby.ast.LoopExpression;
import goruby.ast.ModuleExpression;
import goruby.ast.Nil;
import goruby.ast.PrefixExpression;
import goruby.ast.Program;
import goruby.ast.RescueBlock;
import goruby.ast.ReturnStatement;
import goruby.ast.ScopedIdentifier;
import goruby.ast.Self;
import goruby.ast.Statement;
import goruby.ast.StringLiteral;
import goruby.ast.SymbolLiteral;
import goruby.ast.YieldExpression;
import goruby.gotoken.FileSet;
import goruby.token.Type;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.Test;

class ParserTest {

    // ---------------------------------------------------------------- helpers

    /** Result of parseSource/parseExpression: the Go (value, *Errors) pair; errors is null when there were none. */
    record Parsed<T>(T value, Errors errors) {}

    @FunctionalInterface
    interface Sub {
        void run() throws Exception;
    }

    /** Go t.Run: `return` inside the body leaves just this sub-case; failures carry the sub-case name. */
    static void sub(String name, Sub body) throws Exception {
        try {
            body.run();
        } catch (AssertionError e) {
            throw new AssertionError("[" + name + "] " + e.getMessage(), e);
        }
    }

    // go: parser.parseMode
    static Mode parseMode = null;

    // go: parser.TestMain
    // (flag `parser.mode` -> system property `parser.mode`, default "ParseComments"; resolved lazily on first use
    // so that every test, not the class, fails at the stub)
    static Mode parseMode() {
        if (parseMode == null) {
            String mode = System.getProperty("parser.mode", "ParseComments");
            Mode m = Parsers.parseModes.get(mode);
            if (m == null) {
                fail("Unknown parse mode " + mode);
            }
            parseMode = m;
        }
        return parseMode;
    }

    // go: parser.infix
    record Infix(Object left, String operator, Object right) {}

    // go: parser.parseSource
    static Parsed<Program> parseSource(String src, Mode... modes) throws IOException {
        Mode mode = parseMode();
        for (Mode m : modes) {
            mode = new Mode(mode.bits() | m.bits());
        }
        try {
            return new Parsed<>(Parsers.parseFile(new FileSet(), "", src, mode), null);
        } catch (Errors e) {
            return new Parsed<>(null, e);
        }
    }

    // go: parser.parseExpression
    static Parsed<Expression> parseExpression(String src, Mode... modes) throws IOException {
        Mode mode = parseMode();
        for (Mode m : modes) {
            mode = new Mode(mode.bits() | m.bits());
        }
        try {
            return new Parsed<>(Parsers.parseExprFrom(new FileSet(), "", src, mode), null);
        } catch (Errors e) {
            return new Parsed<>(null, e);
        }
    }

    // go: parser.compareFirstParserError
    static void compareFirstParserError(Throwable expected, Errors actual) {
        if (expected == null && actual == null) {
            return;
        }
        if (expected == null) {
            fail("Expected no error, got " + actual.getClass().getSimpleName() + ":" + actual.getMessage());
        }
        assertNotNull(actual, "Expected error " + expected.getMessage() + ", got no error");
        Throwable firstErr = actual.errors.get(0);
        String err = firstErr.getMessage();
        int firstSpace = err.indexOf(' ');
        err = err.substring(firstSpace + 1);
        assertEquals(expected.getMessage(), err, "Expected first parser error to equal " + expected.getMessage() + ", got " + firstErr.getMessage());
    }

    // go: parser.checkParserErrors
    static void checkParserErrors(Errors err) {
        if (err == null) {
            return;
        }
        StringBuilder sb = new StringBuilder("parser has " + err.errors.size() + " errors");
        for (Throwable e : err.errors) {
            sb.append('\n').append(e.getMessage());
        }
        fail(sb.toString());
    }

    /** parseSource + checkParserErrors, returning the program. */
    static Program parse(String src) throws IOException {
        Parsed<Program> r = parseSource(src);
        checkParserErrors(r.errors());
        return r.value();
    }

    /** parseExpression + checkParserErrors, returning the expression. */
    static Expression parseExpr(String src) throws IOException {
        Parsed<Expression> r = parseExpression(src);
        checkParserErrors(r.errors());
        return r.value();
    }

    /** Go: len(program.Statements) == 1 and Statements[0].(*ast.ExpressionStatement). */
    static ExpressionStatement singleStmt(Program program) {
        assertEquals(1, program.statements.size(), "program.Statements does not contain 1 statements");
        return assertInstanceOf(ExpressionStatement.class, program.statements.get(0), "program.Statements[0] is not ast.ExpressionStatement");
    }

    /** Go: program.Statements[0].(*ast.ExpressionStatement) without a length check. */
    static ExpressionStatement firstStmt(Program program) {
        return assertInstanceOf(ExpressionStatement.class, program.statements.get(0), "program.Statements[0] is not ast.ExpressionStatement");
    }

    static ContextCallExpression callOf(String input) throws IOException {
        Program program = parse(input);
        ExpressionStatement stmt = singleStmt(program);
        return assertInstanceOf(ContextCallExpression.class, stmt.expression, "stmt.Expression is not ast.ContextCallExpression");
    }

    /** Go reflect.TypeOf(x) comparison: exact runtime class, nil for null. */
    static void assertType(Class<?> expected, Object actual, String what) {
        Class<?> actualClass = actual == null ? null : actual.getClass();
        assertSame(expected, actualClass, what + " is not " + expected.getSimpleName() + ". got=" + actualClass);
    }

    /** Go errors.Cause: follow the cause chain to the root. */
    static Throwable cause(Throwable t) {
        while (t.getCause() != null) {
            t = t.getCause();
        }
        return t;
    }

    /** A Go t.Logf-only check: nothing is asserted (the original does not fail here). */
    static void logOnly(Object expected, Object actual) {}

    static Identifier ident(String v) {
        Identifier i = new Identifier();
        i.value = v;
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

    static UnexpectedTokenError unexpected(Type actual, Type... expected) {
        UnexpectedTokenError e = new UnexpectedTokenError();
        e.expectedTokens = new ArrayList<>(List.of(expected));
        e.actualToken = actual;
        return e;
    }

    record FuncParam(String name, Object defaultValue) {}

    // go: parser.testExpression
    static boolean testExpression(Expression exp, Object expected) {
        if (expected instanceof Infix inf) {
            return testInfixExpression(exp, inf.left(), inf.operator(), inf.right());
        }
        return testLiteralExpression(exp, expected);
    }

    // go: parser.testInfixExpression
    static boolean testInfixExpression(Expression exp, Object left, String operator, Object right) {
        if (!(exp instanceof InfixExpression opExp)) {
            fail("exp is not ast.OperatorExpression. got=" + exp);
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
        fail("type of expression not handled. got=" + exp);
        return false;
    }

    // go: parser.testStringLiteral
    static boolean testStringLiteral(Expression sl, String value) {
        if (!(sl instanceof StringLiteral str)) {
            fail("expression not *ast.StringLiteral. got=" + sl);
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
                fail("expression not *ast.IntegerLiteral. got=" + il);
                return false;
            }
            if (!(prefix.operator.contains("+") || prefix.operator.contains("-"))) {
                fail("unsupported prefix: \"" + prefix.operator + "\"");
                return false;
            }
            String prefixedInt = prefix.operator + prefix.right.toString();
            long i;
            try {
                i = Long.parseLong(prefixedInt);
            } catch (NumberFormatException e) {
                fail("could not parse prefix: " + e.getMessage());
                return false;
            }
            IntegerLiteral replaced = new IntegerLiteral();
            replaced.value = i;
            il = replaced;
        }
        if (!(il instanceof IntegerLiteral integ)) {
            fail("expression not *ast.IntegerLiteral. got=" + il);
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
            fail("exp not *ast.Identifier. got=" + exp);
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
            fail("exp not *ast.SymbolLiteral. got=" + exp);
            return false;
        }
        if (!symbol.value.toString().equals(value)) {
            fail("symbol.Value not " + value + ". got=" + symbol.value);
            return false;
        }
        return true;
    }

    // go: parser.testIdentifier
    static boolean testIdentifier(Expression exp, String value) {
        if (!(exp instanceof Identifier ident)) {
            fail("exp not *ast.Identifier. got=" + exp);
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
            fail("exp not *ast.Boolean. got=" + exp);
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
            fail("expr not *ast.ArrayLiteral. got=" + expr);
            return false;
        }
        if (array.elements.size() != value.size()) {
            fail("len(array.Elements) not " + value.size() + ". got=" + array.elements.size());
        }
        List<String> arr = new ArrayList<>();
        for (Expression v : array.elements) {
            arr.add(v.toString());
        }
        if (!arr.equals(value)) {
            // Go only logs here and reports false; no failure is recorded
            return false;
        }
        return true;
    }

    // go: parser.testHashLiteral
    static boolean testHashLiteral(Expression expr, Map<String, String> value) {
        if (!(expr instanceof HashLiteral hash)) {
            fail("expr not *ast.HashLiteral. got=" + expr);
            return false;
        }
        Map<String, String> hashMap = new java.util.HashMap<>();
        for (Map.Entry<Expression, Expression> e : hash.map.entrySet()) {
            hashMap.put(e.getKey().toString(), e.getValue().toString());
        }
        if (!hashMap.equals(value)) {
            // Go only logs here and reports false; no failure is recorded
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ tests

    // go: parser.TestBlockCapture
    @org.junit.jupiter.api.Order(5)
    @ParameterizedTest(name = "{0}")
    @MethodSource("blockCaptureCases")
    void testBlockCapture(String desc, String input, Expression result, Throwable err) throws Exception {
        Parsed<Expression> r = parseExpression(input);
        compareFirstParserError(err, r.errors());

        assertTrue(Asts.equal(r.value(), result), "Expected AST node to equal " + result + ", got " + r.value());
    }

    static Stream<Arguments> blockCaptureCases() {
        FunctionLiteral c1 = new FunctionLiteral();
        c1.name = ident("foo");
        c1.capturedBlock = blockCapture("block");

        FunctionLiteral c2 = new FunctionLiteral();
        c2.name = ident("foo");
        c2.parameters = new ArrayList<>(List.of(param("x"), param("y")));
        c2.capturedBlock = blockCapture("block");

        FunctionLiteral c5 = new FunctionLiteral();
        c5.name = ident("foo");
        c5.parameters = new ArrayList<>();
        c5.body = new BlockStatement();
        c5.body.statements = new ArrayList<>(List.of(exprStmt(blockCapture("block"))));

        FunctionLiteral c6 = new FunctionLiteral();
        c6.name = ident("foo");
        c6.parameters = new ArrayList<>();
        ContextCallExpression each = new ContextCallExpression();
        each.function = ident("each");
        each.arguments = new ArrayList<>(List.of(blockCapture("block")));
        c6.body = new BlockStatement();
        c6.body.statements = new ArrayList<>(List.of(exprStmt(each)));

        return Stream.of(
                Arguments.of("block capture in func params as only argument", "def foo &block; end", c1, null),
                Arguments.of("block capture in func params as last arguments", "def foo x, y, &block; end", c2, null),
                Arguments.of(
                        "block capture in func params not last arguments",
                        "def foo x, &block, y; end",
                        null,
                        unexpected(Type.COMMA, Type.NEWLINE, Type.SEMICOLON)),
                Arguments.of(
                        "block capture in func params on integer",
                        "def foo &2; end",
                        null,
                        unexpected(Type.INT, Type.IDENT)),
                Arguments.of(
                        "block capture only statement in func body",
                        "\n\t\t\tdef foo\n\t\t\t\t&block\n\t\t\tend",
                        c5,
                        null),
                Arguments.of(
                        "block capture as arg on call in func body",
                        "\n\t\t\tdef foo\n\t\t\t\teach &block\n\t\t\tend",
                        c6,
                        null));
    }

    // go: parser.TestAssignment
    @org.junit.jupiter.api.Order(6)
    @ParameterizedTest(name = "{0}")
    @MethodSource("assignmentCases")
    void testAssignment(String name, String input, Class<?> leftType, Class<?> rightType) throws Exception {
        Program program = parse(input);

        assertEquals(1, program.statements.size(), "program.Statements does not contain 1 statements");
        ExpressionStatement stmt = assertInstanceOf(ExpressionStatement.class, program.statements.get(0));
        Assignment assign = assertInstanceOf(Assignment.class, stmt.expression, "stmt.Expression is not *ast.Assignment");

        assertType(leftType, assign.left, "assign.Left");
        assertType(rightType, assign.right, "assign.Right");
    }

    static Stream<Arguments> assignmentCases() {
        return Stream.of(
                Arguments.of("hash index assignment", "x[:foo] = 3", IndexExpression.class, IntegerLiteral.class),
                Arguments.of("instance varibale", "@x = 3", InstanceVariable.class, IntegerLiteral.class),
                Arguments.of("local varibale", "x = 3", Identifier.class, IntegerLiteral.class),
                Arguments.of("method call with block on rhs", "x = foo { |x| }", Identifier.class, ContextCallExpression.class));
    }

    // go: parser.TestAssignmentOperator
    @org.junit.jupiter.api.Order(7)
    @ParameterizedTest(name = "{0}")
    @MethodSource("assignmentOperatorCases")
    void testAssignmentOperator(String name, String input, Class<?> leftType, String rightOperator) throws Exception {
        Program program = parse(input);

        assertEquals(1, program.statements.size(), "program.Statements does not contain 1 statements");
        ExpressionStatement stmt = assertInstanceOf(ExpressionStatement.class, program.statements.get(0));
        Assignment assign = assertInstanceOf(Assignment.class, stmt.expression, "stmt.Expression is not *ast.Assignment");

        assertType(leftType, assign.left, "assign.Left");

        InfixExpression infix = assertInstanceOf(InfixExpression.class, assign.right, "Expected right assign type to be InfixExpression");
        assertEquals(rightOperator, infix.operator, "Expected right assign infix operator to be " + rightOperator);
    }

    static Stream<Arguments> assignmentOperatorCases() {
        return Stream.of(Arguments.of("-=", "x -= 3", Identifier.class, "-"));
    }

    // go: parser.TestVariableExpression
    @org.junit.jupiter.api.Order(8)
    @Test
    void testVariableExpression() throws Exception {
        sub("valid variable expressions", () -> {
            String[][] tests = {
                {"x = 5;", "x", "5"},
                {"x = 5_0;", "x", "50"},
                {"y = true;", "y", "true"},
                {"foobar = y;", "foobar", "y"},
                {"foobar = (12 + 2 * bar) - x;", "foobar", "((12 + (2 * bar)) - x)"},
            };

            for (String[] tt : tests) {
                Program program = parse(tt[0]);

                ExpressionStatement stmt = singleStmt(program);
                Assignment variable = assertInstanceOf(Assignment.class, stmt.expression, "stmt.Expression is not *ast.VariableAssignment");

                if (!testIdentifier(variable.left, tt[1])) {
                    return;
                }

                String val = variable.right.toString();
                assertEquals(tt[2], val, "Expected variable value to equal " + tt[2] + ", got " + val);
            }
        });
        sub("const assignment within function", () -> {
            String[][] tests = {
                {"single const assign", "\n\t\t\t\tdef foo\n\t\t\t\t\tTen = 10\n\t\t\t\tend"},
                {"const assign as multiassign", "\n\t\t\t\tdef foo\n\t\t\t\t\tx, Ten = 10, 20\n\t\t\t\tend"},
            };
            // Go: fmt.Errorf("dynamic constant assignment") -> a plain IllegalStateException with that message
            String expectedMessage = "dynamic constant assignment";

            for (String[] tt : tests) {
                sub(tt[0], () -> {
                    Parsed<Expression> r = parseExpression(tt[1]);
                    Errors errs = r.errors();

                    assertNotNull(errs, "Expected error, got nil");

                    List<Throwable> errors = errs.errors;
                    assertEquals(1, errors.size(), "Exected one error, got " + errors.size());

                    Throwable actual = errors.get(0);
                    assertSame(IllegalStateException.class, actual.getClass(), "Expected error to be a plain error, got " + actual);
                    assertEquals(expectedMessage, actual.getMessage(), "Expected error to equal\n" + expectedMessage + "\n\tgot\n" + actual.getMessage());
                    assertNull(actual.getCause(), "Expected error without cause, got " + actual.getCause());
                });
            }
        });
    }

    // go: parser.TestWhileExpression
    @org.junit.jupiter.api.Order(9)
    @ParameterizedTest(name = "{0}")
    @MethodSource("whileCases")
    void testWhileExpression(String name, String input) throws Exception {
        Program program = parse(input);

        ExpressionStatement stmt = singleStmt(program);
        assertInstanceOf(LoopExpression.class, stmt.expression, "stmt.Expression is not LoopExpression");
    }

    static Stream<Arguments> whileCases() {
        return Stream.of(
                Arguments.of("with explicit do", "\n\t\t\twhile x < y do\n\t\t\t\tx += x\n\t\t\tend"),
                Arguments.of("without explicit do", "\n\t\t\twhile x < y\n\t\t\t\tx += x\n\t\t\tend"));
    }

    // go: parser.TestGlobalAssignment
    @org.junit.jupiter.api.Order(10)
    @Test
    void testGlobalAssignment() throws Exception {
        String input = "$foo = 3";

        Program program = parse(input);

        ExpressionStatement stmt = singleStmt(program);
        Assignment variable = assertInstanceOf(Assignment.class, stmt.expression, "stmt.Expression is not Assignment");

        String expectedGlobal = "$foo";

        if (!testGlobal(variable.left, expectedGlobal)) {
            return;
        }

        String val = variable.right.toString();

        String expectedValue = "3";

        assertEquals(expectedValue, val, "Expected variable value to equal " + expectedValue + ", got " + val);
    }

    // go: parser.TestParseMultiAssignment
    @org.junit.jupiter.api.Order(11)
    @ParameterizedTest(name = "{0}")
    @MethodSource("multiAssignmentCases")
    void testParseMultiAssignment(String input, List<String> variables, List<String> values) throws Exception {
        Expression expr = parseExpr(input);

        Assignment assign = assertInstanceOf(Assignment.class, expr, "Expected expression to be Assignment");

        ExpressionList left = assertInstanceOf(ExpressionList.class, assign.left, "Expected left to be ExpressionList");

        List<String> actualVars = new ArrayList<>();
        for (Expression v : left) {
            actualVars.add(v.toString());
        }

        assertEquals(variables, actualVars, "Expected variable identifiers to equal " + variables + ", got " + actualVars);

        assertEquals(String.join(", ", values), assign.right.toString(), "Expected variable values to equal " + values + ", got " + assign.right.toString());
    }

    static Stream<Arguments> multiAssignmentCases() {
        return Stream.of(
                Arguments.of("x, y, z = 3, 4, 5;", List.of("x", "y", "z"), List.of("3", "4", "5")),
                Arguments.of("x, y = 3, 4;", List.of("x", "y"), List.of("3", "4")),
                Arguments.of("x, y, z = 3, 4;", List.of("x", "y", "z"), List.of("3", "4")),
                Arguments.of("x, y, z = 3;", List.of("x", "y", "z"), List.of("3")),
                Arguments.of("x[0], @y, $z, A = 3, 4, 5, 6;", List.of("(x[0])", "@y", "$z", "A"), List.of("3", "4", "5", "6")));
    }

    // go: parser.TestInstanceVariable
    @org.junit.jupiter.api.Order(12)
    @Test
    void testInstanceVariable() throws Exception {
        String input = "@foo";

        Program program = parse(input);

        ExpressionStatement stmt = singleStmt(program);
        InstanceVariable instVar = assertInstanceOf(InstanceVariable.class, stmt.expression, "Expression not InstanceVariable");

        testLiteralExpression(instVar.name, "foo");
    }

    record Rescue(List<String> classes, String exception, String body) {}

    // go: parser.TestExceptionHandling
    @org.junit.jupiter.api.Order(13)
    @Test
    void testExceptionHandling() throws Exception {
        record Case(String input, String body, List<Rescue> rescues) {}
        List<Case> tests = List.of(
                new Case("\nbegin\nend\n", "", List.of()),
                new Case("\nbegin\n\t2\nend\n", "2", List.of()),
                new Case("\nbegin\n\t2\nrescue\n\t3\nend\n", "2", List.of(new Rescue(List.of(), "", "3"))),
                new Case("\nbegin\n\t2\nrescue Error\n\t3\nend\n", "2", List.of(new Rescue(List.of("Error"), "", "3"))),
                new Case(
                        "\nbegin\n\t2\nrescue Error, StandardError\n\t3\nend\n",
                        "2",
                        List.of(new Rescue(List.of("Error", "StandardError"), "", "3"))),
                new Case("\nbegin\n\t2\nrescue => e\n\t3\nend\n", "2", List.of(new Rescue(List.of(), "e", "3"))),
                new Case(
                        "\nbegin\n\t2\nrescue Error => e\n\t3\nend\n",
                        "2",
                        List.of(new Rescue(List.of("Error"), "e", "3"))));

        for (Case tt : tests) {
            Program program = parse(tt.input());

            ExpressionStatement stmt = singleStmt(program);
            ExceptionHandlingBlock begin = assertInstanceOf(ExceptionHandlingBlock.class, stmt.expression, "Expression not ExceptionHandlingBlock");

            String body = begin.tryBody.toString();
            assertEquals(tt.body(), body, "Expected TryBody to equal\n" + tt.body() + "\n\tgot\n" + body);

            assertEquals(tt.rescues().size(), begin.rescues.size(), "Expected " + tt.rescues().size() + " rescue blocks, got " + begin.rescues.size());

            List<Rescue> rescues = new ArrayList<>();
            for (RescueBlock r : begin.rescues) {
                List<String> classes = new ArrayList<>();
                for (Identifier ec : r.exceptionClasses) {
                    classes.add(ec.toString());
                }
                String exception = "";
                if (r.exception != null) {
                    exception = r.exception.toString();
                }
                rescues.add(new Rescue(classes, exception, r.body.toString()));
            }

            assertEquals(tt.rescues(), rescues, "Expected rescues to equal\n" + tt.rescues() + "\n\tgot\n" + rescues);
        }
    }

    // go: parser.TestReturnStatements
    @org.junit.jupiter.api.Order(14)
    @Test
    void testReturnStatements() throws Exception {
        Object[][] tests = {
            {"return 5;", 5},
            {"return true;", true},
            {"return foobar;", "foobar"},
            {"return 3, 5, 8;", List.of("3", "5", "8")},
        };

        for (Object[] tt : tests) {
            Program program = parse((String) tt[0]);

            assertEquals(1, program.statements.size(), "program.Statements does not contain 1 statements");

            Statement stmt = program.statements.get(0);
            ReturnStatement returnStmt = assertInstanceOf(ReturnStatement.class, stmt, "stmt not *ast.returnStatement");
            assertEquals("return", returnStmt.tokenLiteral(), "returnStmt.TokenLiteral not 'return'");
            assertTrue(testLiteralExpression(returnStmt.returnValue, tt[1]), "return value for " + tt[0]);
        }
    }

    // go: parser.TestParseComment
    @org.junit.jupiter.api.Order(15)
    @Test
    void testParseComment() throws Exception {
        sub("line comment newline", () -> {
            String[][] tests = {
                {"# a comment\n", " a comment"},
                {"# a comment", " a comment"},
                {"# a comment;", " a comment;"},
            };

            for (String[] tt : tests) {
                Program program = parse(tt[0]);

                assertEquals(1, program.statements.size(), "program has not enough statements");

                Comment comment = assertInstanceOf(Comment.class, program.statements.get(0), "Expected program.Statements[0] to be Comment");

                assertEquals(tt[1], comment.value, "Expected comment value to equal " + tt[1] + ", got " + comment.value);
            }
        });
        sub("inline comment", () -> {
            String[][] tests = {
                {"foo # a comment\n", " a comment"},
                {"foo # a comment", " a comment"},
                {"foo # a comment;", " a comment;"},
            };

            for (String[] tt : tests) {
                Program program = parse(tt[0]);

                assertEquals(2, program.statements.size(), "program has not enough statements");

                Comment comment = assertInstanceOf(Comment.class, program.statements.get(1), "Expected program.Statements[1] to be Comment");

                assertEquals(tt[1], comment.value, "Expected comment value to equal " + tt[1] + ", got " + comment.value);
            }
        });
    }

    // go: parser.TestIdentifierExpression
    @org.junit.jupiter.api.Order(16)
    @Test
    void testIdentifierExpression() throws Exception {
        sub("local variable", () -> {
            Program program = parse("foobar;");

            ExpressionStatement stmt = singleStmt(program);

            Identifier ident = assertInstanceOf(Identifier.class, stmt.expression, "expression not *ast.Identifier");
            assertEquals("foobar", ident.value, "ident.Value not foobar");
            assertEquals("foobar", ident.tokenLiteral(), "ident.TokenLiteral not foobar");
        });
        sub("constant", () -> {
            Program program = parse("Foobar;");

            ExpressionStatement stmt = singleStmt(program);

            Identifier ident = assertInstanceOf(Identifier.class, stmt.expression, "expression not *ast.Identifier");
            assertEquals("Foobar", ident.value, "ident.Value not Foobar");
            assertEquals("Foobar", ident.tokenLiteral(), "ident.TokenLiteral not Foobar");
        });
    }

    // go: parser.TestGlobalExpression
    @org.junit.jupiter.api.Order(17)
    @Test
    void testGlobalExpression() throws Exception {
        Program program = parse("$foobar;");

        ExpressionStatement stmt = singleStmt(program);

        Global global = assertInstanceOf(Global.class, stmt.expression, "expression not *ast.Global");
        assertEquals("$foobar", global.value, "ident.Value not $foobar");
        assertEquals("$foobar", global.tokenLiteral(), "global.TokenLiteral not $foobar");
    }

    // go: parser.TestScopedIdentifierExpression
    @org.junit.jupiter.api.Order(18)
    @Test
    void testScopedIdentifierExpression() throws Exception {
        Program program = parse("A::B");

        ExpressionStatement stmt = singleStmt(program);

        assertInstanceOf(ScopedIdentifier.class, stmt.expression, "Expected expression to be *ast.ScopedIdentifier");
    }

    // go: parser.TestSelfExpression
    @org.junit.jupiter.api.Order(19)
    @Test
    void testSelfExpression() throws Exception {
        Program program = parse("self;");

        ExpressionStatement stmt = singleStmt(program);

        assertInstanceOf(Self.class, stmt.expression, "expression not *ast.Self");
    }

    // go: parser.TestKeyword__FILE__
    @org.junit.jupiter.api.Order(20)
    @Test
    void testKeyword__FILE__() throws Exception {
        sub("keyword found", () -> {
            String input = "__FILE__;";

            Program program = null;
            try {
                program = Parsers.parseFile(new FileSet(), "a_filename.rb", input, new Mode(0));
            } catch (Errors e) {
                checkParserErrors(e);
            }

            ExpressionStatement stmt = singleStmt(program);

            Keyword__FILE__ file = assertInstanceOf(Keyword__FILE__.class, stmt.expression, "expression not *ast.Keyword__FILE__");

            String expected = "a_filename.rb";

            assertEquals(expected, file.filename, "Expected filename to equal " + expected + ", got " + file.filename);
        });
        sub("assignment to keyword", () -> {
            String input = "__FILE__ = 42;";

            Parsed<Program> r = parseSource(input);

            String expected = "1:9: Can't assign to __FILE__";

            assertNotNull(r.errors(), "Expected parser errors, got nil");
            List<Throwable> parserErrors = r.errors().errors;
            assertEquals(1, parserErrors.size(), "Expected one error, got " + parserErrors.size() + ": " + r.errors().getMessage());

            assertEquals(expected, parserErrors.get(0).getMessage(), "Expected error to equal\n" + expected + "\n\tgot\n" + parserErrors.get(0).getMessage());
        });
    }

    // go: parser.TestYieldExpression
    @org.junit.jupiter.api.Order(21)
    @Test
    void testYieldExpression() throws Exception {
        Object[][] tests = {
            {"yield;", List.of()},
            {"yield 1, 2 + 3;", List.of("1", "(2 + 3)")},
            {"yield(1, 2 + 3);", List.of("1", "(2 + 3)")},
        };

        for (Object[] tt : tests) {
            @SuppressWarnings("unchecked")
            List<String> expectedArgs = (List<String>) tt[1];
            Program program = parse((String) tt[0]);

            ExpressionStatement stmt = singleStmt(program);

            YieldExpression yieldExp = assertInstanceOf(YieldExpression.class, stmt.expression, "expression not *ast.YieldExpression");

            assertEquals(expectedArgs.size(), yieldExp.arguments.size(), "Expected " + expectedArgs.size() + " arguments, got " + yieldExp.arguments.size());

            List<String> actualArgs = new ArrayList<>();
            for (Expression arg : yieldExp.arguments) {
                actualArgs.add(arg.toString());
            }

            assertEquals(expectedArgs, actualArgs, "Expected arguments to equal\n" + expectedArgs + "\n\tgot\n" + actualArgs);
        }
    }

    // go: parser.TestIntegerLiteralExpression
    @org.junit.jupiter.api.Order(22)
    @Test
    void testIntegerLiteralExpression() throws Exception {
        Program program = parse("5;");

        ExpressionStatement stmt = singleStmt(program);

        IntegerLiteral literal = assertInstanceOf(IntegerLiteral.class, stmt.expression, "expression not *ast.IntegerLiteral");
        assertEquals(5L, literal.value, "expression.Value not 5");
        assertEquals("5", literal.tokenLiteral(), "expression.TokenLiteral not 5");
    }

    // go: parser.TestParsingPrefixExpressions
    @org.junit.jupiter.api.Order(23)
    @Test
    void testParsingPrefixExpressions() throws Exception {
        Object[][] prefixTests = {
            {"!5;", "!", 5},
            {"-15;", "-", 15},
            {"!foobar;", "!", "foobar"},
            {"-foobar;", "-", "foobar"},
            {"!true;", "!", true},
            {"!false;", "!", false},
        };

        for (Object[] tt : prefixTests) {
            Program program = parse((String) tt[0]);

            ExpressionStatement stmt = singleStmt(program);

            PrefixExpression exp = assertInstanceOf(PrefixExpression.class, stmt.expression, "stmt is not ast.PrefixExpression");
            assertEquals(tt[1], exp.operator, "exp.Operator is not '" + tt[1] + "'. got=" + exp.operator);
            if (!testLiteralExpression(exp.right, tt[2])) {
                return;
            }
        }
    }

    // go: parser.TestParsingInfixExpressions
    @org.junit.jupiter.api.Order(24)
    @Test
    void testParsingInfixExpressions() throws Exception {
        sub("literal expressions", () -> {
            Object[][] infixTests = {
                {"5 + 5;", 5, "+", 5},
                {"5 - 5;", 5, "-", 5},
                {"5 * 5;", 5, "*", 5},
                {"5 / 5;", 5, "/", 5},
                {"5 % 5;", 5, "%", 5},
                {"5 > 5;", 5, ">", 5},
                {"5 < 5;", 5, "<", 5},
                {"5 >= 5;", 5, ">=", 5},
                {"5 <= 5;", 5, "<=", 5},
                {"5 == 5;", 5, "==", 5},
                {"5 != 5;", 5, "!=", 5},
                {"5 <=> 5;", 5, "<=>", 5},
                {"foobar + barfoo;", "foobar", "+", "barfoo"},
                {"foobar - barfoo;", "foobar", "-", "barfoo"},
                {"foobar * barfoo;", "foobar", "*", "barfoo"},
                {"foobar / barfoo;", "foobar", "/", "barfoo"},
                {"foobar > barfoo;", "foobar", ">", "barfoo"},
                {"foobar < barfoo;", "foobar", "<", "barfoo"},
                {"foobar == barfoo;", "foobar", "==", "barfoo"},
                {"foobar <=> barfoo;", "foobar", "<=>", "barfoo"},
                {"foobar != barfoo;", "foobar", "!=", "barfoo"},
                {"true == true", true, "==", true},
                {"true != false", true, "!=", false},
                {"false == false", false, "==", false},
                {"false || false", false, "||", false},
                {"false && false", false, "&&", false},
            };

            for (Object[] tt : infixTests) {
                Program program = parse((String) tt[0]);

                ExpressionStatement stmt = singleStmt(program);

                if (!testInfixExpression(stmt.expression, tt[1], (String) tt[2], tt[3])) {
                    return;
                }
            }
        });
        sub("symbols expressions", () -> {
            Program program = parse(":bar <=> 13");

            ExpressionStatement stmt = singleStmt(program);

            assertInstanceOf(InfixExpression.class, stmt.expression, "stmt.Expression is not InfixExpression");
        });
        sub("call expression no args", () -> {
            Program program = parse("foo.bar <=> 13");

            ExpressionStatement stmt = singleStmt(program);

            assertInstanceOf(InfixExpression.class, stmt.expression, "stmt.Expression is not InfixExpression");
        });
        sub("call expression with one arg", () -> {
            Program program = parse("foo.bar 3 <=> 13");

            ExpressionStatement stmt = singleStmt(program);

            assertInstanceOf(ContextCallExpression.class, stmt.expression, "stmt.Expression is not ContextCallExpression");
        });
        sub("call expression with two args", () -> {
            Program program = parse("foo.bar 3, 5 <=> 13");

            ExpressionStatement stmt = singleStmt(program);

            assertInstanceOf(ContextCallExpression.class, stmt.expression, "stmt.Expression is not ContextCallExpression");
        });
        sub("complex infix with call expression with just a block", () -> {
            Expression expr = parseExpr("1 + 21 * 8 - 3 <=> foo { |x| x }");

            assertInstanceOf(InfixExpression.class, expr, "stmt.Expression is not InfixExpression");
        });
        sub("easy infix with call expression with just a block", () -> {
            Expression expr = parseExpr("1 <=> foo { |x| x }");

            assertInstanceOf(InfixExpression.class, expr, "stmt.Expression is not InfixExpression");
        });
    }

    // go: parser.TestOperatorPrecedenceParsing
    @org.junit.jupiter.api.Order(25)
    @ParameterizedTest(name = "{0}")
    @MethodSource("operatorPrecedenceCases")
    void testOperatorPrecedenceParsing(String input, String expected) throws Exception {
        Program program = parse(input);

        String actual = program.toString();
        assertEquals(expected, actual, "expected=\"" + expected + "\", got=\"" + actual + "\"");
    }

    static Stream<Arguments> operatorPrecedenceCases() {
        return Stream.of(
                Arguments.of("-a * b", "((-a) * b)"),
                Arguments.of("!-a", "(!(-a))"),
                Arguments.of("a + b + c", "((a + b) + c)"),
                Arguments.of("a + b - c", "((a + b) - c)"),
                Arguments.of("a * b * c", "((a * b) * c)"),
                Arguments.of("a * b / c", "((a * b) / c)"),
                Arguments.of("a + b / c", "(a + (b / c))"),
                Arguments.of("a + b * c + d / e - f", "(((a + (b * c)) + (d / e)) - f)"),
                Arguments.of("3 + 4; -5 * 5", "(3 + 4)\n((-5) * 5)"),
                Arguments.of("5 > 4 == 3 < 4", "((5 > 4) == (3 < 4))"),
                Arguments.of("5 < 4 != 3 > 4", "((5 < 4) != (3 > 4))"),
                Arguments.of("3 + 4 * 5 == 3 * 1 + 4 * 5", "((3 + (4 * 5)) == ((3 * 1) + (4 * 5)))"),
                Arguments.of("3 + 4 * 5 == 3 * 1 + 4 * 5", "((3 + (4 * 5)) == ((3 * 1) + (4 * 5)))"),
                Arguments.of("true | true", "(true | true)"),
                Arguments.of("true & true", "(true & true)"),
                Arguments.of("3 > 5 == false", "((3 > 5) == false)"),
                Arguments.of("3 < 5 == true", "((3 < 5) == true)"),
                Arguments.of("1 + (2 + 3) + 4", "((1 + (2 + 3)) + 4)"),
                Arguments.of("(5 + 5) * 2", "((5 + 5) * 2)"),
                Arguments.of("2 / (5 + 5)", "(2 / (5 + 5))"),
                Arguments.of("(5 + 5) * 2 * (5 + 5)", "(((5 + 5) * 2) * (5 + 5))"),
                Arguments.of("-(5 + 5)", "(-(5 + 5))"),
                Arguments.of("!(true == true)", "(!(true == true))"),
                Arguments.of("a + add(b * c) + d", "((a + add((b * c))) + d)"),
                Arguments.of("add(a, b, 1, 2 * 3, 4 + 5, add(6, 7 * 8))", "add(a, b, 1, (2 * 3), (4 + 5), add(6, (7 * 8)))"),
                Arguments.of("add(a + b + c * d / f + g)", "add((((a + b) + ((c * d) / f)) + g))"),
                Arguments.of("add(a + b + c * d / f + g)", "add((((a + b) + ((c * d) / f)) + g))"),
                Arguments.of("x = 12 * 3;", "x = (12 * 3)"),
                Arguments.of("x = 3 + 4 * 3;", "x = (3 + (4 * 3))"),
                Arguments.of("x = add(4) * 3;", "x = (add(4) * 3)"),
                Arguments.of("add(x = add(4) * 3);", "add(x = (add(4) * 3))"),
                Arguments.of("a = b = 0;", "a = (b = 0)"),
                Arguments.of("a * [1, 2, 3, 4][b * c] * d", "((a * ([1, 2, 3, 4][(b * c)])) * d)"),
                Arguments.of("add(a * b[2], b[1], 2 * [1, 2][1])", "add((a * (b[2])), (b[1]), (2 * ([1, 2][1])))"));
    }

    // go: parser.TestBlockExpression
    @org.junit.jupiter.api.Order(26)
    @Test
    void testBlockExpression() throws Exception {
        record Case(String input, List<Identifier> expectedArguments, String expectedBody) {}
        List<Case> tests = List.of(
                new Case("method { x }", List.of(), "x"),
                new Case("method { |x| x }", List.of(ident("x")), "x"),
                new Case("method do; x; end", List.of(), "x"),
                new Case("\n\t\t\tmethod do\n\t\t\t\tx\n\t\t\tend", List.of(), "x"),
                new Case("method do |x| x; end", List.of(ident("x")), "x"),
                new Case("method do |x|\n\t\t\t\tx\n\t\t\tend", List.of(ident("x")), "x"));

        for (Case tt : tests) {
            Program program = parse(tt.input());

            ExpressionStatement stmt = singleStmt(program);

            ContextCallExpression call = assertInstanceOf(ContextCallExpression.class, stmt.expression, "exp not *ast.ContextCallExpression");

            BlockExpression block = call.block;
            assertNotNull(block, "Expected block not to be nil");

            assertEquals(tt.expectedArguments().size(), block.parameters.size(), "Expected " + tt.expectedArguments().size() + " parameters, got " + block.parameters.size());

            for (int i = 0; i < block.parameters.size(); i++) {
                FunctionParameter arg = block.parameters.get(i);
                Identifier expected = tt.expectedArguments().get(i);
                String expectedArg = expected.toString();
                String actualArg = arg.toString();

                assertEquals(expectedArg, actualArg, "Expected block argument " + i + " to equal\n" + expectedArg + "\n\tgot\n" + actualArg);
            }

            String body = block.body.toString();
            assertEquals(tt.expectedBody(), body, "Expected body to equal\n" + tt.expectedBody() + "\n\tgot\n" + body);
        }
    }

    // go: parser.TestBooleanExpression
    @org.junit.jupiter.api.Order(27)
    @Test
    void testBooleanExpression() throws Exception {
        Object[][] tests = {
            {"true;", true},
            {"false;", false},
        };

        for (Object[] tt : tests) {
            Program program = parse((String) tt[0]);

            ExpressionStatement stmt = singleStmt(program);

            Boolean_ boolean_ = assertInstanceOf(Boolean_.class, stmt.expression, "exp not *ast.Boolean");
            assertEquals(tt[1], boolean_.value, "boolean.Value not " + tt[1] + ". got=" + boolean_.value);
        }
    }

    // go: parser.TestNilExpression
    @org.junit.jupiter.api.Order(28)
    @Test
    void testNilExpression() throws Exception {
        Program program = parse("nil;");

        ExpressionStatement stmt = singleStmt(program);

        assertInstanceOf(Nil.class, stmt.expression, "exp not *ast.Nil");
    }

    /** Concatenation of the String() of every statement, each of which must be an ExpressionStatement. */
    static String consequenceBody(BlockStatement block) {
        String body = "";
        for (Statement stmt : block.statements) {
            ExpressionStatement consequence = assertInstanceOf(ExpressionStatement.class, stmt, "Statements[0] is not ast.ExpressionStatement");
            body += consequence.expression.toString();
        }
        return body;
    }

    // go: parser.TestConditionalExpression
    @org.junit.jupiter.api.Order(29)
    @Test
    void testConditionalExpression() throws Exception {
        sub("with operator expression", () -> {
            // input, condition left, operator, right, consequence
            String[][] tests = {
                {"if x < y\n\t\t\tx\n\t\t\tend", "x", "<", "y", "x"},
                {"if x < y then\n\t\t\tx\n\t\t\tend", "x", "<", "y", "x"},
                {"if x < y; x\n\t\t\tend", "x", "<", "y", "x"},
                {"if x < y\n\t\t\tif x == 3\n\t\t\ty\n\t\t\tend\n\t\t\tx\n\t\t\tend", "x", "<", "y", "if(x == 3) y endx"},
                {"if x < y\n\t\t\tx = Object x\n\t\t\tend", "x", "<", "y", "x = (Object(x))"},
                {"x 3 if x < y", "x", "<", "y", "x(3)"},
                {"x.add 3 if x < y", "x", "<", "y", "x.add(3)"},
                {"yield 3 if x < y", "x", "<", "y", "yield 3"},
                {"yield self if x < y", "x", "<", "y", "yield self"},
                {"unless x < y\n\t\t\tx\n\t\t\tend", "x", "<", "y", "x"},
                {"unless x < y then\n\t\t\tx\n\t\t\tend", "x", "<", "y", "x"},
                {"unless x < y; x\n\t\t\tend", "x", "<", "y", "x"},
                {"unless x < y\n\t\t\tif x == 3\n\t\t\ty\n\t\t\tend\n\t\t\tx\n\t\t\tend", "x", "<", "y", "if(x == 3) y endx"},
                {"unless x < y\n\t\t\tx = Object x\n\t\t\tend", "x", "<", "y", "x = (Object(x))"},
                {"x = 3 if x < y", "x", "<", "y", "x = 3"},
                {"@x = 3 if x < y", "x", "<", "y", "@x = 3"},
                {"x = 3 unless x < y", "x", "<", "y", "x = 3"},
                {"@x = 3 unless x < y", "x", "<", "y", "@x = 3"},
                {"x 3 unless x < y", "x", "<", "y", "x(3)"},
                {"x.add 3 unless x < y", "x", "<", "y", "x.add(3)"},
                {"yield 3 unless x < y", "x", "<", "y", "yield 3"},
                {"yield self unless x < y", "x", "<", "y", "yield self"},
            };

            for (String[] tt : tests) {
                sub("expression " + tt[0], () -> {
                    Program program = parse(tt[0]);

                    ExpressionStatement stmt = singleStmt(program);

                    ConditionalExpression exp = assertInstanceOf(ConditionalExpression.class, stmt.expression, "stmt.Expression is not ConditionalExpression");

                    if (!testInfixExpression(exp.condition, tt[1], tt[2], tt[3])) {
                        return;
                    }

                    String consequenceBody = consequenceBody(exp.consequence);

                    assertEquals(tt[4], consequenceBody, "Expected consequence to equal \"" + tt[4] + "\", got \"" + consequenceBody + "\"");

                    assertNull(exp.alternative, "exp.Alternative.Statements was not nil. got=" + exp.alternative);
                });
            }
        });
        sub("with method call expression", () -> {
            // input, condContext, condMethod, condArg, consequence
            String[][] tests = {
                {"unless x.exist? :y\n\t\t\tx\n\t\t\tend", "x", "exist?", "y", "x"},
                {"unless x.exist? :y\n\t\t\tx = Object x\n\t\t\tend", "x", "exist?", "y", "x = Object x"},
                {"unless x.exist? :y\n\t\t\tx\n\t\t\tend", "x", "exist?", "y", "x"},
                {"unless x.exist? :y\n\t\t\tx = Object x\n\t\t\tend", "x", "exist?", "y", "x = Object x"},
            };

            for (String[] tt : tests) {
                Program program = parse(tt[0]);

                ExpressionStatement stmt = singleStmt(program);

                ConditionalExpression exp = assertInstanceOf(ConditionalExpression.class, stmt.expression, "stmt.Expression is not ConditionalExpression");

                ContextCallExpression call = assertInstanceOf(ContextCallExpression.class, exp.condition, "exp.Condition is not ContextCallExpression");

                // The next checks only t.Logf in Go (no t.Fail): nothing is asserted on the compared values.
                logOnly(tt[2], call.function.toString());

                List<String> args = new ArrayList<>();
                for (Expression a : call.arguments) {
                    args.add(a.toString());
                }
                logOnly(tt[3], String.join(" ", args));

                logOnly(tt[1], call.context.toString());

                logOnly(tt[4], consequenceBody(exp.consequence));

                assertNull(exp.alternative, "exp.Alternative.Statements was not nil. got=" + exp.alternative);
            }
        });
    }

    // go: parser.TestConditionalExpressionWithAlternative
    @org.junit.jupiter.api.Order(30)
    @Test
    void testConditionalExpressionWithAlternative() throws Exception {
        // name, input, condition[3], consequence, alternative
        record Case(String name, String input, String[] condition, String consequence, String alternative) {}
        List<Case> tests = List.of(
                new Case(
                        "regular if else",
                        "\n\t\t\tif x < y\n\t\t\t\tx\n\t\t\telse\n\t\t\t\ty\n\t\t\tend",
                        new String[] {"x", "<", "y"},
                        "x",
                        "y"),
                new Case("tenary if", "x < y ? x : y;", new String[] {"x", "<", "y"}, "x", "y"),
                new Case("tenary if with symbol as consequence", "x < y ? :x : y;", new String[] {"x", "<", "y"}, ":x", "y"),
                new Case("tenary if with symbol as alternative", "x < y ? x : :y;", new String[] {"x", "<", "y"}, "x", ":y"));

        for (Case tt : tests) {
            sub(tt.name(), () -> {
                Program program = parse(tt.input());

                ExpressionStatement stmt = singleStmt(program);

                ConditionalExpression exp = assertInstanceOf(ConditionalExpression.class, stmt.expression, "stmt.Expression is not ast.IfExpression");

                if (!testInfixExpression(exp.condition, tt.condition()[0], tt.condition()[1], tt.condition()[2])) {
                    return;
                }

                assertEquals(1, exp.consequence.statements.size(), "consequence is not 1 statements");

                ExpressionStatement consequence = assertInstanceOf(ExpressionStatement.class, exp.consequence.statements.get(0), "Statements[0] is not ast.ExpressionStatement");

                if (!testLiteralExpression(consequence.expression, tt.consequence())) {
                    return;
                }

                assertEquals(1, exp.alternative.statements.size(), "exp.Alternative.Statements does not contain 1 statements");

                ExpressionStatement alternative = assertInstanceOf(ExpressionStatement.class, exp.alternative.statements.get(0), "Statements[0] is not ast.ExpressionStatement");

                if (!testLiteralExpression(alternative.expression, tt.alternative())) {
                    return;
                }
            });
        }
        sub("tenary if with call as consequence", () -> {
            String input = "x < y ? x.foo : y;";
            String[] condition = {"x", "<", "y"};
            String consequenceWant = "x.foo()";
            String alternativeWant = "y";

            Program program = parse(input);

            ExpressionStatement stmt = singleStmt(program);

            ConditionalExpression exp = assertInstanceOf(ConditionalExpression.class, stmt.expression, "stmt.Expression is not ast.IfExpression");

            if (!testInfixExpression(exp.condition, condition[0], condition[1], condition[2])) {
                return;
            }

            assertEquals(1, exp.consequence.statements.size(), "consequence is not 1 statements");

            ExpressionStatement consequence = assertInstanceOf(ExpressionStatement.class, exp.consequence.statements.get(0), "Statements[0] is not ast.ExpressionStatement");

            assertEquals(consequenceWant, consequence.toString(), "Expected consequence to equal " + consequenceWant + ", got " + consequence);

            assertEquals(1, exp.alternative.statements.size(), "exp.Alternative.Statements does not contain 1 statements");

            ExpressionStatement alternative = assertInstanceOf(ExpressionStatement.class, exp.alternative.statements.get(0), "Statements[0] is not ast.ExpressionStatement");

            if (!testLiteralExpression(alternative.expression, alternativeWant)) {
                return;
            }
        });
    }

    // go: parser.TestFunctionLiteralParsing
    @org.junit.jupiter.api.Order(31)
    @Test
    void testFunctionLiteralParsing() throws Exception {
        record Case(String desc, String input, String receiver, String name, List<FuncParam> parameters, String bodyStatement) {}
        List<FuncParam> xy = List.of(new FuncParam("x", null), new FuncParam("y", null));
        List<Case> tests = List.of(
                new Case("with parens", "def foo(x, y)\n\t\t\t  x + y\n          end", "", "foo", xy, "(x + y)"),
                new Case("without parens", "def bar x, y\n          x + y\n          end", "", "bar", xy, "(x + y)"),
                new Case("without arguments", "def qux\n          x + y\n          end", "", "qux", List.of(), "(x + y)"),
                new Case("expression separator semicolon no arguments", "def qux; x + y; end", "", "qux", List.of(), "(x + y)"),
                new Case("expression separator semicolon two arguments", "def foo x, y; x + y; end", "", "foo", xy, "(x + y)"),
                new Case("expression separator semicolon with parens and two arguments", "def foo(x, y); x + y; end", "", "foo", xy, "(x + y)"),
                new Case("upcase function name", "def Qux\n          x + y\n          end\n          ", "", "Qux", List.of(), "(x + y)"),
                new Case(
                        "two arguments with defaults without parens",
                        "def foo x = 2, y = 3\n          x + y\n          end\n          ",
                        "",
                        "foo",
                        List.of(new FuncParam("x", 2), new FuncParam("y", 3)),
                        "(x + y)"),
                new Case("operator as function name", "def <=>\n          x + y\n          end\n          ", "", "<=>", List.of(), "(x + y)"),
                new Case("function on local variable context", "def a.qux\n          x + y\n          end", "a", "qux", List.of(), "(x + y)"),
                new Case("function on const context", "def A.qux\n          x + y\n          end", "A", "qux", List.of(), "(x + y)"),
                new Case("upcase function on const context", "def A.Qux\n          x + y\n          end", "A", "Qux", List.of(), "(x + y)"),
                new Case("function on self context", "def self.qux\n          x + y\n          end", "self", "qux", List.of(), "(x + y)"));

        for (Case tt : tests) {
            sub(tt.desc(), () -> {
                Program program = parse(tt.input());

                ExpressionStatement stmt = singleStmt(program);

                FunctionLiteral function = assertInstanceOf(FunctionLiteral.class, stmt.expression, "stmt.Expression is not ast.FunctionLiteral");

                String receiver = "";
                if (function.receiver != null) {
                    receiver = function.receiver.value;
                }
                assertEquals(tt.receiver(), receiver, "function receiver wrong, want " + tt.receiver() + ", got " + receiver);

                String functionName = function.name.value;
                assertEquals(tt.name(), functionName, "function name wrong, want " + tt.name() + ", got " + functionName);

                assertEquals(tt.parameters().size(), function.parameters.size(), "function literal parameters wrong");

                for (int i = 0; i < function.parameters.size(); i++) {
                    FunctionParameter p = function.parameters.get(i);
                    testLiteralExpression(p.name, tt.parameters().get(i).name());
                    testLiteralExpression(p.default_, tt.parameters().get(i).defaultValue());
                }

                assertEquals(1, function.body.statements.size(), "function.Body.Statements has not 1 statements");

                ExpressionStatement bodyStmt = assertInstanceOf(ExpressionStatement.class, function.body.statements.get(0), "function body stmt is not ast.ExpressionStatement");

                String statement = bodyStmt.toString();
                assertEquals(tt.bodyStatement(), statement, "Expected body statement to equal\n" + tt.bodyStatement() + "\n\tgot\n" + statement);
            });
        }
        sub("test function rescue block", () -> {
            String input = "\n\t\t\tdef foo\n\t\t\t\t3\n\t\t\trescue Exception => e\n\t\t\t\tputs e\n\t\t\tend\n\t\t";

            Program program = parse(input);

            ExpressionStatement stmt = singleStmt(program);

            assertInstanceOf(FunctionLiteral.class, stmt.expression, "stmt.Expression is not FunctionLiteral");
        });
    }

    // go: parser.TestBlockExpressionParsing
    @org.junit.jupiter.api.Order(32)
    @ParameterizedTest(name = "{0}")
    @MethodSource("blockExpressionParsingCases")
    void testBlockExpressionParsing(String input, List<String> parameters, String bodyStatement) throws Exception {
        Program program = parse(input);

        ExpressionStatement stmt = singleStmt(program);

        ContextCallExpression call = assertInstanceOf(ContextCallExpression.class, stmt.expression, "stmt.Expression is not *ast.ContextCallExpression");

        BlockExpression block = call.block;

        assertNotNull(block, "Expected block not to be nil");

        assertEquals(parameters.size(), block.parameters.size(), "block literal parameters wrong");

        for (int i = 0; i < block.parameters.size(); i++) {
            testLiteralExpression(block.parameters.get(i).name, parameters.get(i));
        }

        assertEquals(1, block.body.statements.size(), "block.Body.Statements has not 1 statements");

        ExpressionStatement bodyStmt = assertInstanceOf(ExpressionStatement.class, block.body.statements.get(0), "block body stmt is not ast.ExpressionStatement");

        String statement = bodyStmt.toString();
        assertEquals(bodyStatement, statement, "Expected body statement to equal\n" + bodyStatement + "\n\tgot\n" + statement);
    }

    static Stream<Arguments> blockExpressionParsingCases() {
        return Stream.of(
                Arguments.of("method do |x, y|\n          x + y\n          end", List.of("x", "y"), "(x + y)"),
                Arguments.of("method do\n          x + y\n          end", List.of(), "(x + y)"),
                Arguments.of("method do ; x + y; end", List.of(), "(x + y)"),
                Arguments.of("method do |x, y|; x + y; end", List.of("x", "y"), "(x + y)"),
                Arguments.of("method do |x, y|; x + y; end", List.of("x", "y"), "(x + y)"),
                Arguments.of("method { |x, y|\n\t\t\t  x + y\n\t\t\t  }", List.of("x", "y"), "(x + y)"),
                Arguments.of("method {\n          x + y\n          }", List.of(), "(x + y)"),
                Arguments.of("method { x + y; }", List.of(), "(x + y)"),
                Arguments.of("method { |x, y|; x + y; }", List.of("x", "y"), "(x + y)"),
                Arguments.of("method { |x, y|; x + y; }", List.of("x", "y"), "(x + y)"),
                Arguments.of("method { |x, y|; x.add y }", List.of("x", "y"), "x.add(y)"));
    }

    // go: parser.TestFunctionParameterParsing
    @org.junit.jupiter.api.Order(33)
    @ParameterizedTest(name = "{0}")
    @MethodSource("functionParameterCases")
    void testFunctionParameterParsing(String desc, String input, List<FuncParam> expectedParams) throws Exception {
        Program program = parse(input);

        ExpressionStatement stmt = firstStmt(program);
        FunctionLiteral function = assertInstanceOf(FunctionLiteral.class, stmt.expression, "stmt.Expression is not FunctionLiteral");

        assertEquals(expectedParams.size(), function.parameters.size(), "length parameters wrong");

        for (int i = 0; i < expectedParams.size(); i++) {
            FuncParam ident = expectedParams.get(i);
            testLiteralExpression(function.parameters.get(i).name, ident.name());
            testLiteralExpression(function.parameters.get(i).default_, ident.defaultValue());
        }
    }

    static Stream<Arguments> functionParameterCases() {
        return Stream.of(
                Arguments.of("no params with parens", "def fn(); end", List.of()),
                Arguments.of("one param with parens", "def fn(x); end", List.of(new FuncParam("x", null))),
                Arguments.of(
                        "multiple params with parens",
                        "def fn(x, y, z); end",
                        List.of(new FuncParam("x", null), new FuncParam("y", null), new FuncParam("z", null))),
                Arguments.of(
                        "multiple params first two defaults with parens",
                        "def fn(x = 3, y = 18, z); end",
                        List.of(new FuncParam("x", 3), new FuncParam("y", 18), new FuncParam("z", null))),
                Arguments.of(
                        "multiple params middle default with parens",
                        "def fn(x, y = 18, z); end",
                        List.of(new FuncParam("x", null), new FuncParam("y", 18), new FuncParam("z", null))),
                Arguments.of(
                        "multiple params last default with parens",
                        "def fn(x, y, z = 1); end",
                        List.of(new FuncParam("x", null), new FuncParam("y", null), new FuncParam("z", 1))),
                Arguments.of(
                        "multiple params last array splat with parens",
                        "def fn(x, y, *z); end",
                        List.of(new FuncParam("x", null), new FuncParam("y", null), new FuncParam("z", null))),
                Arguments.of("one param array splat with parens", "def fn(*x); end", List.of(new FuncParam("x", null))),
                Arguments.of(
                        "multiple params last block capture with parens",
                        "def fn(x, y, &z); end",
                        List.of(new FuncParam("x", null), new FuncParam("y", null))),
                Arguments.of("one param block capture with parens", "def fn(&x); end", List.of()));
    }

    // go: parser.TestBlockParameterParsing
    @org.junit.jupiter.api.Order(34)
    @ParameterizedTest(name = "{0}")
    @MethodSource("blockParameterCases")
    void testBlockParameterParsing(String desc, String input, List<FuncParam> expectedParams) throws Exception {
        Program program = parse(input);

        ExpressionStatement stmt = firstStmt(program);
        ContextCallExpression call = assertInstanceOf(ContextCallExpression.class, stmt.expression, "stmt.Expression is not *ast.ContextCallExpression");

        BlockExpression block = call.block;

        assertNotNull(block, "Expected block not to be nil");

        assertEquals(expectedParams.size(), block.parameters.size(), "length parameters wrong");

        for (int i = 0; i < expectedParams.size(); i++) {
            FuncParam ident = expectedParams.get(i);
            testLiteralExpression(block.parameters.get(i).name, ident.name());
            testLiteralExpression(block.parameters.get(i).default_, ident.defaultValue());
        }
    }

    static Stream<Arguments> blockParameterCases() {
        FuncParam x = new FuncParam("x", null);
        FuncParam y = new FuncParam("y", null);
        FuncParam z = new FuncParam("z", null);
        return Stream.of(
                Arguments.of("empty brace block", "method {}", List.of()),
                Arguments.of("empty brace block params", "method { || }", List.of()),
                Arguments.of("one brace block param", "method { |x| }", List.of(x)),
                Arguments.of("multiple brace block params", "method { |x, y, z| }", List.of(x, y, z)),
                Arguments.of("empty do block", "method do; end", List.of()),
                Arguments.of("empty do block params", "method do ||; end", List.of()),
                Arguments.of("one do block param", "method do |x|; end", List.of(x)),
                Arguments.of("multiple do block params", "method do |x, y, z|; end", List.of(x, y, z)),
                Arguments.of(
                        "multiple brace block params with defaults",
                        "method { |x = 3, y = 2, z| }",
                        List.of(new FuncParam("x", 3), new FuncParam("y", 2), z)),
                Arguments.of(
                        "multiple do block params starting defaults",
                        "method do |x = 1, y = 8, z|; end",
                        List.of(new FuncParam("x", 1), new FuncParam("y", 8), z)),
                Arguments.of(
                        "multiple brace block params with middle default",
                        "method { |x, y = 2, z| }",
                        List.of(x, new FuncParam("y", 2), z)),
                Arguments.of(
                        "multiple do block params with middle default",
                        "method do |x, y = 8, z|; end",
                        List.of(x, new FuncParam("y", 8), z)),
                Arguments.of(
                        "multiple brace block params last defaults",
                        "method { |x, y, z = 2| }",
                        List.of(x, y, new FuncParam("z", 2))),
                Arguments.of(
                        "multiple do block params last defaults",
                        "method do |x, y, z = 4|; end",
                        List.of(x, y, new FuncParam("z", 4))));
    }

    // go: parser.TestCallExpressionParsing
    @org.junit.jupiter.api.Order(35)
    @Test
    void testCallExpressionParsing() throws Exception {
        record Case(String desc, String input, String context, String funcName, List<Object> arguments, boolean hasBlock, List<String> blockParams) {}
        List<Object> threeArgs = List.of(1, new Infix(2, "*", 3), new Infix(4, "+", 5));
        List<Case> testCases = List.of(
                new Case("with parens", "add(1, 2 * 3, 4 + 5);", "", "add", threeArgs, false, List.of()),
                new Case("without parens", "add 1, 2 * 3, 4 + 5;", "", "add", threeArgs, false, List.of()),
                new Case("with parens and brace block", "add(1, 2 * 3, 4 + 5) { |x| x };", "", "add", threeArgs, true, List.of("x")),
                new Case("with parens and do block", "add(1, 2 * 3, 4 + 5) do |x| x; end;", "", "add", threeArgs, true, List.of("x")),
                new Case("without parens with block", "add 1, 2 * 3, 4 + 5 { |x| x };", "", "add", threeArgs, true, List.of("x")),
                new Case("without parens without args with block", "add { |x| x };", "", "add", List.of(), true, List.of("x")));

        for (Case tt : testCases) {
            sub(tt.desc(), () -> {
                Expression expr = parseExpr(tt.input());

                ContextCallExpression call = assertInstanceOf(ContextCallExpression.class, expr, "expression is not ContextCallExpression");

                if (!testIdentifier(call.function, tt.funcName())) {
                    return;
                }

                if (!tt.context().equals("") && !testIdentifier(call.context, tt.context())) {
                    return;
                }

                assertEquals(tt.arguments().size(), call.arguments.size(), "wrong length of arguments");

                for (int i = 0; i < call.arguments.size(); i++) {
                    testExpression(call.arguments.get(i), tt.arguments().get(i));
                }

                if (tt.hasBlock()) {
                    assertNotNull(call.block, "Expected function block not to be nil");

                    assertEquals(tt.blockParams().size(), call.block.parameters.size(), "wrong length of block parameters");

                    for (int i = 0; i < call.block.parameters.size(); i++) {
                        String expected = tt.blockParams().get(i);
                        String actual = call.block.parameters.get(i).toString();

                        assertEquals(expected, actual, "Expected block param " + i + " to equal\n" + expected + "\n\tgot\n" + actual);
                    }
                }
            });
        }
        sub("with parens and do block", () -> {});
        sub("without parens with block", () -> {});
        sub("without parens", () -> {});
        sub("without parens without args with block", () -> {});
    }

    // go: parser.TestCallExpressionParameterParsing
    @org.junit.jupiter.api.Order(36)
    @ParameterizedTest(name = "{0}")
    @MethodSource("callExpressionParameterCases")
    void testCallExpressionParameterParsing(String input, String expectedIdent, List<String> expectedArgs) throws Exception {
        Program program = parse(input);

        ExpressionStatement stmt = firstStmt(program);
        ContextCallExpression exp = assertInstanceOf(ContextCallExpression.class, stmt.expression, "stmt.Expression is not ast.ContextCallExpression");

        if (!testIdentifier(exp.function, expectedIdent)) {
            return;
        }

        assertEquals(expectedArgs.size(), exp.arguments.size(), "wrong number of arguments");

        for (int i = 0; i < expectedArgs.size(); i++) {
            assertEquals(expectedArgs.get(i), exp.arguments.get(i).toString(), "argument " + i + " wrong");
        }
    }

    static Stream<Arguments> callExpressionParameterCases() {
        return Stream.of(
                Arguments.of("add();", "add", List.of()),
                Arguments.of("add(1);", "add", List.of("1")),
                Arguments.of("add(1, 2 * 3, 4 + 5);", "add", List.of("1", "(2 * 3)", "(4 + 5)")),
                Arguments.of("add 1;", "add", List.of("1")),
                Arguments.of("add \"foo\";", "add", List.of("foo")),
                Arguments.of("add :foo;", "add", List.of(":foo")));
    }

    // go: parser.TestContextCallExpression
    @org.junit.jupiter.api.Order(37)
    @Test
    void testContextCallExpression() throws Exception {
        sub("context call with multiple args with parens", () -> {
            ContextCallExpression exp = callOf("foo.add(1, 2 * 3, 4 + 5);");

            if (!testIdentifier(exp.context, "foo")) {
                return;
            }
            if (!testIdentifier(exp.function, "add")) {
                return;
            }
            assertEquals(3, exp.arguments.size(), "wrong length of arguments");

            testLiteralExpression(exp.arguments.get(0), 1);
            testInfixExpression(exp.arguments.get(1), 2, "*", 3);
            testInfixExpression(exp.arguments.get(2), 4, "+", 5);
        });
        sub("context call with multiple args with parens and block", () -> {
            ContextCallExpression exp = callOf("foo.add(1, 2 * 3, 4 + 5) { |x|x.to_s };");

            if (!testIdentifier(exp.context, "foo")) {
                return;
            }
            if (!testIdentifier(exp.function, "add")) {
                return;
            }
            assertEquals(3, exp.arguments.size(), "wrong length of arguments");

            testLiteralExpression(exp.arguments.get(0), 1);
            testInfixExpression(exp.arguments.get(1), 2, "*", 3);
            testInfixExpression(exp.arguments.get(2), 4, "+", 5);

            assertNotNull(exp.block, "Expected block not to be nil");
        });
        sub("context call with multiple args no parens", () -> {
            ContextCallExpression exp = callOf("foo.add 1, 2 * 3, 4 + 5;");

            if (!testIdentifier(exp.context, "foo")) {
                return;
            }
            if (!testIdentifier(exp.function, "add")) {
                return;
            }
            assertEquals(3, exp.arguments.size(), "wrong length of arguments");

            testLiteralExpression(exp.arguments.get(0), 1);
            testInfixExpression(exp.arguments.get(1), 2, "*", 3);
            testInfixExpression(exp.arguments.get(2), 4, "+", 5);
        });
        sub("context call with multiple args no parens with block", () -> {
            ContextCallExpression exp = callOf("foo.add 1, 2 * 3, 4 + 5 { |x| x };");

            if (!testIdentifier(exp.context, "foo")) {
                return;
            }
            if (!testIdentifier(exp.function, "add")) {
                return;
            }
            assertEquals(3, exp.arguments.size(), "wrong length of arguments");

            testLiteralExpression(exp.arguments.get(0), 1);
            testInfixExpression(exp.arguments.get(1), 2, "*", 3);
            testInfixExpression(exp.arguments.get(2), 4, "+", 5);

            assertNotNull(exp.block, "Expected block not to be nil");
        });
        sub("context call with no args", () -> {
            ContextCallExpression exp = callOf("foo.add;");

            if (!testIdentifier(exp.context, "foo")) {
                return;
            }
            if (!testIdentifier(exp.function, "add")) {
                return;
            }
            assertEquals(0, exp.arguments.size(), "wrong length of arguments");
        });
        sub("context call on self with no args", () -> {
            ContextCallExpression exp = callOf("self.add;");

            assertInstanceOf(Self.class, exp.context, "exp.Context is not ast.Self");

            if (!testIdentifier(exp.function, "add")) {
                return;
            }
            assertEquals(0, exp.arguments.size(), "wrong length of arguments");
        });
        sub("context call on self with no dot", () -> {
            Parsed<Program> r = parseSource("self add;");

            assertNotNull(r.errors(), "Expected parser error, got nil");

            List<Throwable> errs = r.errors().errors;
            Throwable cause = cause(errs.get(0));

            UnexpectedTokenError unexpectErr = assertInstanceOf(UnexpectedTokenError.class, cause, "Expected err to be unexpectedTokenError, got " + cause.getClass());

            {
                List<Type> expected = List.of(Type.NEWLINE, Type.SEMICOLON, Type.DOT, Type.EOF);
                List<Type> actual = unexpectErr.expectedTokens;
                assertEquals(expected, actual, "Expected error to equal\n" + expected + "\n\tgot\n" + actual);
            }

            {
                Type expected = Type.IDENT;
                Type actual = unexpectErr.actualToken;
                assertEquals(expected, actual, "Expected error to equal\n" + expected + "\n\tgot\n" + actual);
            }
        });
        sub("context call on nonident with no dot", () -> {
            ContextCallExpression exp = callOf("1 add;");

            if (!testIntegerLiteral(exp.context, 1)) {
                return;
            }
            if (!testIdentifier(exp.function, "add")) {
                return;
            }
            assertEquals(0, exp.arguments.size(), "wrong length of arguments");
        });
        sub("context call on nonident with dot", () -> {
            ContextCallExpression exp = callOf("1.add");

            if (!testIntegerLiteral(exp.context, 1)) {
                return;
            }
            if (!testIdentifier(exp.function, "add")) {
                return;
            }
            assertEquals(0, exp.arguments.size(), "wrong length of arguments");
        });
        sub("context call on nonident with no dot multiargs", () -> {
            ContextCallExpression exp = callOf("1 add 1");

            if (!testIntegerLiteral(exp.context, 1)) {
                return;
            }
            if (!testIdentifier(exp.function, "add")) {
                return;
            }
            assertEquals(1, exp.arguments.size(), "wrong length of arguments");

            if (!testIntegerLiteral(exp.arguments.get(0), 1)) {
                return;
            }
        });
        sub("context call on ident with no dot", () -> {
            ContextCallExpression exp = callOf("foo add;");

            if (!testIdentifier(exp.function, "foo")) {
                return;
            }
            assertEquals(1, exp.arguments.size(), "wrong length of arguments");

            if (!testIdentifier(exp.arguments.get(0), "add")) {
                return;
            }
        });
        sub("context call on const with no dot", () -> {
            ContextCallExpression exp = callOf("Integer add;");

            if (!testIdentifier(exp.function, "Integer")) {
                return;
            }
            assertEquals(1, exp.arguments.size(), "wrong length of arguments");

            if (!testIdentifier(exp.arguments.get(0), "add")) {
                return;
            }
        });
        sub("context call on ident with no dot Const as arg", () -> {
            ContextCallExpression exp = callOf("add Integer;");

            if (!testIdentifier(exp.function, "add")) {
                return;
            }
            assertEquals(1, exp.arguments.size(), "wrong length of arguments");

            if (!testIdentifier(exp.arguments.get(0), "Integer")) {
                return;
            }
        });
        sub("chained context call with dot without parens", () -> {
            ContextCallExpression exp = callOf("foo.add.bar;");

            ContextCallExpression context = assertInstanceOf(ContextCallExpression.class, exp.context, "expr.Context is not ast.ContextCallExpression");

            if (!testIdentifier(context.context, "foo")) {
                return;
            }
            if (!testIdentifier(context.function, "add")) {
                return;
            }
            assertEquals(0, context.arguments.size(), "wrong length of arguments");

            if (!testIdentifier(exp.function, "bar")) {
                return;
            }
            assertEquals(0, exp.arguments.size(), "wrong length of arguments");
        });
        sub("chained context call with dot without parens", () -> {
            ContextCallExpression exp = callOf("1.add.bar;");

            ContextCallExpression context = assertInstanceOf(ContextCallExpression.class, exp.context, "expr.Context is not ast.ContextCallExpression");

            if (!testIntegerLiteral(context.context, 1)) {
                return;
            }
            if (!testIdentifier(context.function, "add")) {
                return;
            }
            assertEquals(0, context.arguments.size(), "wrong length of arguments");

            if (!testIdentifier(exp.function, "bar")) {
                return;
            }
            assertEquals(0, exp.arguments.size(), "wrong length of arguments");
        });
        sub("chained context call with dot with parens", () -> {
            ContextCallExpression exp = callOf("foo.add().bar();");

            ContextCallExpression context = assertInstanceOf(ContextCallExpression.class, exp.context, "expr.Context is not ast.ContextCallExpression");

            if (!testIdentifier(context.function, "add")) {
                return;
            }
            assertEquals(0, context.arguments.size(), "wrong length of arguments");

            if (!testIdentifier(exp.function, "bar")) {
                return;
            }
            assertEquals(0, exp.arguments.size(), "wrong length of arguments");
        });
        sub("scope as context call", () -> {
            ContextCallExpression exp = callOf("foo.add::bar;");

            ContextCallExpression context = assertInstanceOf(ContextCallExpression.class, exp.context, "expr.Context is not ast.ContextCallExpression");

            if (!testIdentifier(context.function, "add")) {
                return;
            }
            assertEquals(0, context.arguments.size(), "wrong length of arguments");

            if (!testIdentifier(exp.function, "bar")) {
                return;
            }
            assertEquals(0, exp.arguments.size(), "wrong length of arguments");
        });
        sub("allow `class` as method name", () -> {
            ContextCallExpression expr = callOf("foo.class;");

            if (!testIdentifier(expr.context, "foo")) {
                return;
            }
            if (!testIdentifier(expr.function, "class")) {
                return;
            }
        });
        sub("allow operators as method name", () -> {
            ContextCallExpression expr = callOf("foo.<=>;");

            if (!testIdentifier(expr.context, "foo")) {
                return;
            }
            if (!testIdentifier(expr.function, "<=>")) {
                return;
            }
        });
    }

    // go: parser.TestStringLiteralExpression
    @org.junit.jupiter.api.Order(38)
    @Test
    void testStringLiteralExpression() throws Exception {
        Program program = parse("\"hello world\";");

        ExpressionStatement stmt = firstStmt(program);
        StringLiteral literal = assertInstanceOf(StringLiteral.class, stmt.expression, "exp not *ast.StringLiteral");

        assertEquals("hello world", literal.value, "literal.Value not \"hello world\". got=\"" + literal.value + "\"");
    }

    // go: parser.TestSymbolExpression
    @org.junit.jupiter.api.Order(39)
    @Test
    void testSymbolExpression() throws Exception {
        String[][] tests = {
            {":symbol;", "symbol"},
            {":\"symbol\";", "symbol"},
            {":'symbol';", "symbol"},
        };

        for (String[] tt : tests) {
            Program program = parse(tt[0]);

            ExpressionStatement stmt = firstStmt(program);
            SymbolLiteral literal = assertInstanceOf(SymbolLiteral.class, stmt.expression, "exp not *ast.SymbolLiteral");

            assertEquals(tt[1], literal.value.toString(), "literal.Value not \"" + tt[1] + "\". got=\"" + literal.value + "\"");
        }
    }

    // go: parser.TestParsingArrayLiterals
    @org.junit.jupiter.api.Order(40)
    @Test
    void testParsingArrayLiterals() throws Exception {
        String input = "[1, 2 * 2, 3 + 3, {'foo'=>2}]";
        Program program = parse(input);

        assertEquals(1, program.statements.size(), "Expected only one statement, got " + program.statements.size());

        ExpressionStatement stmt = firstStmt(program);
        ArrayLiteral array = assertInstanceOf(ArrayLiteral.class, stmt.expression, "exp not ast.ArrayLiteral");

        assertEquals(4, array.elements.size(), "len(array.Elements) not 4");
        testIntegerLiteral(array.elements.get(0), 1);
        testInfixExpression(array.elements.get(1), 2, "*", 2);
        testInfixExpression(array.elements.get(2), 3, "+", 3);
        testHashLiteral(array.elements.get(3), Map.of("foo", "2"));
    }

    // go: parser.TestParsingIndexExpressions
    @org.junit.jupiter.api.Order(41)
    @Test
    void testParsingIndexExpressions() throws Exception {
        sub("one arg as index", () -> {
            Program program = parse("myArray[1 + 1]");

            ExpressionStatement stmt = firstStmt(program);
            IndexExpression indexExp = assertInstanceOf(IndexExpression.class, stmt.expression, "exp not *ast.IndexExpression");

            if (!testIdentifier(indexExp.left, "myArray")) {
                return;
            }

            if (!testInfixExpression(indexExp.index, 1, "+", 1)) {
                return;
            }
        });
        sub("two args as index", () -> {
            sub("integers", () -> {
                Program program = parse("myArray[1, 1]");

                ExpressionStatement stmt = firstStmt(program);
                IndexExpression indexExp = assertInstanceOf(IndexExpression.class, stmt.expression, "exp not *ast.IndexExpression");

                if (!testIdentifier(indexExp.left, "myArray")) {
                    return;
                }

                if (!testIntegerLiteral(indexExp.index, 1)) {
                    return;
                }

                if (!testIntegerLiteral(indexExp.length, 1)) {
                    return;
                }
            });
            sub("method calls as index", () -> {
                Program program = parse("myArray[foo.bar, 1]");

                ExpressionStatement stmt = firstStmt(program);
                IndexExpression indexExp = assertInstanceOf(IndexExpression.class, stmt.expression, "exp not *ast.IndexExpression");

                if (!testIdentifier(indexExp.left, "myArray")) {
                    return;
                }

                String index = indexExp.index.toString();
                assertEquals("foo.bar()", index, "Expected index arg to equal foo.bar(), got " + index);

                if (!testIntegerLiteral(indexExp.length, 1)) {
                    return;
                }
            });
            sub("method calls as length", () -> {
                Program program = parse("myArray[1, foo.bar]");

                ExpressionStatement stmt = firstStmt(program);
                IndexExpression indexExp = assertInstanceOf(IndexExpression.class, stmt.expression, "exp not *ast.IndexExpression");

                if (!testIdentifier(indexExp.left, "myArray")) {
                    return;
                }

                if (!testIntegerLiteral(indexExp.index, 1)) {
                    return;
                }

                String length = indexExp.length.toString();
                assertEquals("foo.bar()", length, "Expected length arg to equal foo.bar(), got " + length);
            });
        });
    }

    // go: parser.TestParsingModuleExpressions
    @org.junit.jupiter.api.Order(42)
    @Test
    void testParsingModuleExpressions() throws Exception {
        Program program = parse("module A\n3\nend\n");

        ExpressionStatement stmt = firstStmt(program);
        assertInstanceOf(ModuleExpression.class, stmt.expression, "exp not *ast.ModuleExpression");
    }

    // go: parser.TestParsingClassExpressions
    @org.junit.jupiter.api.Order(43)
    @Test
    void testParsingClassExpressions() throws Exception {
        sub("basic class", () -> {
            Program program = parse("class A\n3\nend\n");

            ExpressionStatement stmt = firstStmt(program);
            ClassExpression class_ = assertInstanceOf(ClassExpression.class, stmt.expression, "exp not *ast.ClassExpression");

            String className = "A";
            assertEquals(className, class_.name.toString(), "Expected class name to equal \"" + className + "\", got \"" + class_.name + "\"");
        });
        sub("class with superclass", () -> {
            Program program = parse("class A < B\n3\nend\n");

            ExpressionStatement stmt = firstStmt(program);
            ClassExpression class_ = assertInstanceOf(ClassExpression.class, stmt.expression, "exp not *ast.ClassExpression");

            String className = "A";
            assertEquals(className, class_.name.value, "Expected class name to equal \"" + className + "\", got \"" + class_.name.value + "\"");

            String superclassName = "B";
            assertEquals(superclassName, class_.superClass.value, "Expected superclass name to equal \"" + superclassName + "\", got \"" + class_.superClass.value + "\"");
        });
        sub("downcase class", () -> {
            // Go: t.Skip("evaluate error") -- the sub-case is skipped, nothing after the skip runs
        });
    }

    // go: parser.TestParseHash
    @org.junit.jupiter.api.Order(44)
    @Test
    void testParseHash() throws Exception {
        record Case(String input, Map<String, String> hashMap) {}
        List<Case> tests = List.of(
                new Case("{\"foo\" => 42}", Map.of("foo", "42")),
                new Case("{\"foo\" => 42, \"bar\" => \"baz\"}", Map.of("foo", "42", "bar", "baz")));

        for (Case tt : tests) {
            Program program = parse(tt.input());

            ExpressionStatement stmt = assertInstanceOf(ExpressionStatement.class, program.statements.get(0), "Expected first statement to be *ast.ExpressionStatement");

            testHashLiteral(stmt.expression, tt.hashMap());
        }
    }

    // go: parser.TestIsEOF
    @org.junit.jupiter.api.Order(1)
    @Test
    void testIsEOF() throws Exception {
        sub("Errors with unexpected token EOF", () -> {
            UnexpectedTokenError err = unexpected(Type.EOF, Type.IDENT);

            boolean isEOFErr = Parsers.isEOFError(Parsers.newErrors("", err));

            assertTrue(isEOFErr, "Expected an EOF error, got " + err);
        });
        sub("Errors with unexpected token not EOF", () -> {
            UnexpectedTokenError err = unexpected(Type.NEWLINE, Type.IDENT);

            boolean isEOFErr = Parsers.isEOFError(Parsers.newErrors("", err));

            assertFalse(isEOFErr, "Expected no EOF error, got " + err);
        });
        sub("unexpected token EOF", () -> {
            UnexpectedTokenError err = unexpected(Type.EOF, Type.IDENT);

            boolean isEOFErr = Parsers.isEOFError(err);

            assertTrue(isEOFErr, "Expected an EOF error, got " + err);
        });
        sub("unexpected token not EOF", () -> {
            UnexpectedTokenError err = unexpected(Type.NEWLINE, Type.IDENT);

            boolean isEOFErr = Parsers.isEOFError(err);

            assertFalse(isEOFErr, "Expected no EOF error, got " + err);
        });
        sub("unexpected token EOF wrapped error", () -> {
            UnexpectedTokenError err = unexpected(Type.EOF, Type.IDENT);
            // errors.Wrap(err, "some error")
            Throwable wrapped = new IllegalStateException("some error", err);

            boolean isEOFErr = Parsers.isEOFError(wrapped);

            assertTrue(isEOFErr, "Expected an EOF error, got " + wrapped);
        });
        sub("unexpected token not EOF wrapped error", () -> {
            UnexpectedTokenError err = unexpected(Type.NEWLINE, Type.IDENT);
            Throwable wrapped = new IllegalStateException("some error", err);

            boolean isEOFErr = Parsers.isEOFError(wrapped);

            assertFalse(isEOFErr, "Expected no EOF error, got " + wrapped);
        });
        sub("random error", () -> {
            // errors.New("some error")
            Throwable err = new IllegalStateException("some error");

            boolean isEOFErr = Parsers.isEOFError(err);

            assertFalse(isEOFErr, "Expected no EOF error, got " + err);
        });
    }

    // go: parser.TestIsEOFInsteadOfNewline
    @org.junit.jupiter.api.Order(2)
    @Test
    void testIsEOFInsteadOfNewline() throws Exception {
        sub("Errors with unexpected token EOF, expected token NEWLINE", () -> {
            UnexpectedTokenError err = unexpected(Type.EOF, Type.NEWLINE);

            boolean isEOFNewlineErr = Parsers.isEOFInsteadOfNewlineError(Parsers.newErrors("", err));

            assertTrue(isEOFNewlineErr, "Expected an EOF NEWLINE error, got " + err);
        });
        sub("unexpected token EOF, expected token NEWLINE", () -> {
            UnexpectedTokenError err = unexpected(Type.EOF, Type.NEWLINE);

            boolean isEOFNewlineErr = Parsers.isEOFInsteadOfNewlineError(err);

            assertTrue(isEOFNewlineErr, "Expected an EOF NEWLINE error, got " + err);
        });
        sub("Errors with unexpected token not EOF", () -> {
            UnexpectedTokenError err = unexpected(Type.NEWLINE, Type.IDENT);

            boolean isEOFNewlineErr = Parsers.isEOFInsteadOfNewlineError(Parsers.newErrors("", err));

            assertFalse(isEOFNewlineErr, "Expected no EOF NEWLINE error, got " + err);
        });
        sub("unexpected token not EOF", () -> {
            UnexpectedTokenError err = unexpected(Type.NEWLINE, Type.IDENT);

            boolean isEOFNewlineErr = Parsers.isEOFInsteadOfNewlineError(err);

            assertFalse(isEOFNewlineErr, "Expected no EOF NEWLINE error, got " + err);
        });
        sub("unexpected token EOF expected NEWLINE wrapped error", () -> {
            UnexpectedTokenError err = unexpected(Type.EOF, Type.NEWLINE);
            Throwable wrapped = new IllegalStateException("some error", err);

            boolean isEOFNewlineErr = Parsers.isEOFInsteadOfNewlineError(wrapped);

            assertTrue(isEOFNewlineErr, "Expected an EOF NEWLINE error, got " + wrapped);
        });
        sub("unexpected token EOF expected not NEWLINE wrapped error", () -> {
            UnexpectedTokenError err = unexpected(Type.EOF, Type.IDENT);
            Throwable wrapped = new IllegalStateException("some error", err);

            boolean isEOFNewlineErr = Parsers.isEOFInsteadOfNewlineError(wrapped);

            assertFalse(isEOFNewlineErr, "Expected no EOF NEWLINE error, got " + wrapped);
        });
        sub("unexpected token not EOF wrapped error", () -> {
            UnexpectedTokenError err = unexpected(Type.NEWLINE, Type.IDENT);
            Throwable wrapped = new IllegalStateException("some error", err);

            boolean isEOFNewlineErr = Parsers.isEOFInsteadOfNewlineError(wrapped);

            assertFalse(isEOFNewlineErr, "Expected no EOF NEWLINE error, got " + wrapped);
        });
        sub("random error", () -> {
            Throwable err = new IllegalStateException("some error");

            // the original calls IsEOFError (not IsEOFInsteadOfNewlineError) here
            boolean isEOFErr = Parsers.isEOFError(err);

            assertFalse(isEOFErr, "Expected no EOF NEWLINE error, got " + err);
        });
    }

    /** Go fmt %T of an AST node: "*ast.<Name>" (none of the node types printed here has a Java `_` suffix). */
    static String goType(Object o) {
        return o == null ? "<nil>" : "*ast." + o.getClass().getSimpleName();
    }

    // go: parser.ExampleParseFile
    @org.junit.jupiter.api.Order(3)
    @Test
    void exampleParseFile() throws Exception {
        FileSet fset = new FileSet(); // positions are relative to fset

        String src = "LANG = \"Ruby\"\n\nmodule Foo\n\n\tdef bar()\n\t\tputs \"Hello world\"\n\tend\n\nend";

        // stdout of the Go example, collected line by line (an error would be printed by Go; here it propagates)
        StringBuilder out = new StringBuilder();
        Program f = Parsers.parseFile(fset, "", src, Mode.AllErrors);

        // Print the statements from the programs AST
        for (Statement s : f.statements) {
            if (s instanceof ExpressionStatement exp) {
                out.append(goType(exp.expression)).append('\n');
            } else {
                out.append(goType(s)).append('\n');
            }
        }

        // Go compares the output with the `// output:` comment after trimming surrounding whitespace
        assertEquals("*ast.Assignment\n*ast.ModuleExpression", out.toString().trim());
    }

    // go: parser.ExampleParseExpr
    @org.junit.jupiter.api.Order(4)
    @Test
    void exampleParseExpr() throws Exception {
        String src = "def bar()\n\tputs \"Hello world\"\nend";

        Expression expr = Parsers.parseExpr(src);

        StringBuilder out = new StringBuilder();
        out.append(goType(expr)).append('\n');

        assertEquals("*ast.FunctionLiteral", out.toString().trim());
    }
}
