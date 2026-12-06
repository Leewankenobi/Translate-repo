package goruby.evaluator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import goruby.ast.Program;
import goruby.gotoken.FileSet;
import goruby.object.Array;
import goruby.object.Boolean_;
import goruby.object.Environment;
import goruby.object.Function;
import goruby.object.FunctionParameter;
import goruby.object.Hash;
import goruby.object.Integer_;
import goruby.object.MethodSet;
import goruby.object.Object_;
import goruby.object.Objects;
import goruby.object.RubyClass;
import goruby.object.RubyClassObject;
import goruby.object.RubyMethod;
import goruby.object.RubyObject;
import goruby.object.Self;
import goruby.object.String_;
import goruby.object.Symbol;
import goruby.parser.Errors;
import goruby.parser.Mode;
import goruby.parser.Parsers;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class EvaluatorTest {

    // ------------------------------------------------------------------
    // generic helpers
    // ------------------------------------------------------------------

    interface Sub {
        void run() throws Exception;
    }

    /** Go t.Run: failures carry the sub-case name. */
    static void sub(String name, Sub body) throws Exception {
        try {
            body.run();
        } catch (AssertionError e) {
            throw new AssertionError("[" + name + "] " + e.getMessage(), e);
        }
    }

    /** Go `(T, error)` result: `err` is null for a Go nil error. */
    record Result<T>(T value, RuntimeException err) {}

    /**
     * Calls a function whose Go counterpart returns an error. Only Ruby errors (RuntimeExceptions that
     * are RubyObjects) and plain Go errors (IllegalStateException) are returned as the error value; every
     * other exception (e.g. the TODO stub error) propagates.
     */
    static <T> Result<T> call(Supplier<T> f) {
        try {
            return new Result<>(f.get(), null);
        } catch (RuntimeException e) {
            if (e instanceof RubyObject || e instanceof IllegalStateException) {
                return new Result<>(null, e);
            }
            throw e;
        }
    }

    /** errors.Cause: the root of the getCause() chain (null stays null). */
    static Throwable cause(Throwable e) {
        if (e == null) {
            return null;
        }
        while (e.getCause() != null) {
            e = e.getCause();
        }
        return e;
    }

    static String typeName(Object o) {
        return o == null ? "<nil>" : o.getClass().getSimpleName();
    }

    static Integer_ integer(long v) {
        Integer_ i = new Integer_();
        i.value = v;
        return i;
    }

    static String_ str(String v) {
        String_ s = new String_();
        s.value = v;
        return s;
    }

    static Symbol sym(String v) {
        Symbol s = new Symbol();
        s.value = v;
        return s;
    }

    static Array arr(List<RubyObject> elements) {
        Array a = new Array();
        a.elements = new ArrayList<>(elements);
        return a;
    }

    /** &object.Self{RubyObject: &object.Object{}, Name: "main"} */
    static Self mainSelf() {
        Self s = new Self();
        s.rubyObject = new Object_();
        s.name = "main";
        return s;
    }

    /** Names and String() of all methods that are *object.Function. */
    static Map<String, String> functionMethods(MethodSet methods) {
        Map<String, String> actual = new HashMap<>();
        for (Map.Entry<String, RubyMethod> e : methods.getAll().entrySet()) {
            if (e.getValue() instanceof Function function) {
                actual.put(e.getKey(), function.toString());
            }
        }
        return actual;
    }

    // ------------------------------------------------------------------
    // helpers of the Go test file
    // ------------------------------------------------------------------

    // go: evaluator.mustGet
    static RubyObject mustGet(Optional<RubyObject> obj) {
        if (obj.isEmpty()) {
            throw new IllegalStateException("object not found");
        }
        return obj.get();
    }

    // go: evaluator.testExceptionObject
    static void testExceptionObject(RubyObject obj, String errorMessage) {
        if (!Evaluators.isError(obj)) {
            fail("Expected error or exception, got " + typeName(obj));
        }

        String actual = obj.inspect();

        if (!errorMessage.equals(actual)) {
            fail("Expected obj to stringify to \"" + errorMessage + "\", got \"" + actual + "\"");
        }
    }

    // go: evaluator.testNilObject
    static boolean testNilObject(RubyObject obj) {
        if (obj != Objects.NIL) {
            fail("object is not NIL. got=" + typeName(obj));
            return false;
        }
        return true;
    }

    // go: evaluator.testEval
    static Result<RubyObject> testEval(String input, Environment... context) {
        Environment env = Objects.newEnvironment();
        if (context.length > 0) {
            env = context[0];
        }
        Program program;
        try {
            program = Parsers.parseFile(new FileSet(), "", input, Mode.ParseComments);
        } catch (Errors | IOException e) {
            return new Result<>(null, Objects.newSyntaxError(e));
        }
        final Environment evalEnv = env;
        return call(() -> Evaluators.eval(program, evalEnv));
    }

    // go: evaluator.checkError
    static void checkError(RuntimeException err) {
        if (err != null) {
            fail("Expected no error, got " + typeName(err) + ":" + err.getMessage());
        }
    }

    // go: evaluator.testObject
    static boolean testObject(RubyObject exp, Object expected) {
        if (expected instanceof Integer v) {
            return testIntegerObject(exp, v.longValue());
        } else if (expected instanceof Long v) {
            return testIntegerObject(exp, v);
        } else if (expected instanceof String v) {
            if (v.startsWith(":")) {
                return testSymbolObject(exp, v.substring(1));
            }
            return testStringObject(exp, v);
        } else if (expected instanceof Boolean v) {
            return testBooleanObject(exp, v);
        } else if (expected instanceof Map<?, ?> v) {
            @SuppressWarnings("unchecked")
            Map<String, String> m = (Map<String, String>) v;
            return testHashObject(exp, m);
        } else if (expected instanceof List<?> v) {
            @SuppressWarnings("unchecked")
            List<String> l = (List<String>) v;
            return testArrayObject(exp, l);
        } else if (expected == null) {
            return true;
        }
        fail("type of object not handled. got=" + typeName(exp));
        return false;
    }

    // go: evaluator.testBooleanObject
    static boolean testBooleanObject(RubyObject obj, boolean expected) {
        if (!(obj instanceof Boolean_ result)) {
            fail("object is not Boolean. got=" + typeName(obj));
            return false;
        }
        if (result.value != expected) {
            fail("object has wrong value. got=" + result.value + ", want=" + expected);
            return false;
        }
        return true;
    }

    // go: evaluator.testIntegerObject
    static boolean testIntegerObject(RubyObject obj, long expected) {
        if (!(obj instanceof Integer_ result)) {
            fail("object is not Integer. got=" + typeName(obj));
            return false;
        }
        if (result.value != expected) {
            fail("object has wrong value. got=" + result.value + ", want=" + expected);
            return false;
        }
        return true;
    }

    // go: evaluator.testSymbolObject
    static boolean testSymbolObject(RubyObject obj, String expected) {
        if (!(obj instanceof Symbol result)) {
            fail("object is not Symbol. got=" + typeName(obj));
            return false;
        }
        if (!result.value.equals(expected)) {
            fail("object has wrong value. got=" + result.value + ", want=" + expected);
            return false;
        }
        return true;
    }

    // go: evaluator.testStringObject
    static boolean testStringObject(RubyObject obj, String expected) {
        if (!(obj instanceof String_ result)) {
            fail("object is not String. got=" + typeName(obj));
            return false;
        }
        if (!result.value.equals(expected)) {
            fail("object has wrong value. got=" + result.value + ", want=" + expected);
            return false;
        }
        return true;
    }

    // go: evaluator.testHashObject
    static boolean testHashObject(RubyObject obj, Map<String, String> expected) {
        if (!(obj instanceof Hash result)) {
            fail("object is not Hash. got=" + typeName(obj));
            return false;
        }
        Map<String, String> hashMap = new HashMap<>();
        for (Map.Entry<RubyObject, RubyObject> e : result.map().entrySet()) {
            hashMap.put(e.getKey().inspect(), e.getValue().inspect());
        }
        if (!hashMap.equals(expected)) {
            fail("object has wrong value. got=" + hashMap + ", want=" + expected);
            return false;
        }
        return true;
    }

    // go: evaluator.testArrayObject
    static boolean testArrayObject(RubyObject obj, List<String> expected) {
        if (!(obj instanceof Array result)) {
            fail("object is not Array. got=" + typeName(obj));
            return false;
        }
        List<String> array = new ArrayList<>();
        for (RubyObject v : result.elements) {
            array.add(v.inspect());
        }
        if (!array.equals(expected)) {
            fail("object has wrong value. got=" + array + ", want=" + expected);
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------
    // tests
    // ------------------------------------------------------------------

    // go: evaluator.TestEvalComment
    @org.junit.jupiter.api.Order(1)
    @Test
    void testEvalComment() {
        String input = "5 # five";

        Result<RubyObject> r = testEval(input);
        checkError(r.err());

        long expected = 5;
        testIntegerObject(r.value(), expected);
    }

    // go: evaluator.TestEvalIntegerExpression
    @org.junit.jupiter.api.Order(2)
    @Test
    void testEvalIntegerExpression() {
        Object[][] tests = {
            {"5", 5L},
            {"10", 10L},
            {"-5", -5L},
            {"-10", -10L},
            {"5 + 5 + 5 + 5 - 10", 10L},
            {"2 * 2 * 2 * 2 * 2", 32L},
            {"-50 + 100 + -50", 0L},
            {"5 * 2 + 10", 20L},
            {"5 + 2 * 10", 25L},
            {"20 + 2 * -10", 0L},
            {"50 / 2 * 2 + 10", 60L},
            {"2 * (5 + 10)", 30L},
            {"3 * 3 * 3 + 10", 37L},
            {"3 * (3 * 3) + 10", 37L},
            {"(5 + 10 * 2 + 15 / 3) * 2 + -10", 50L},
            {"5 % 2", 1L},
        };

        for (Object[] tt : tests) {
            Result<RubyObject> r = testEval((String) tt[0], Objects.newMainEnvironment());
            checkError(r.err());
            testIntegerObject(r.value(), (Long) tt[1]);
        }
    }

    // go: evaluator.TestEvalBooleanExpression
    @org.junit.jupiter.api.Order(3)
    @Test
    void testEvalBooleanExpression() {
        Object[][] tests = {
            {"true", true},
            {"false", false},
            {"1 < 2", true},
            {"1 > 2", false},
            {"1 < 1", false},
            {"1 > 1", false},
            {"1 == 1", true},
            {"1 != 1", false},
            {"1 == 2", false},
            {"1 != 2", true},
            {"true == true", true},
            {"false == false", true},
            {"true == false", false},
            {"true != false", true},
            {"false != true", true},
            {"(1 < 2) == true", true},
            {"(1 < 2) == false", false},
            {"(1 > 2) == true", false},
            {"(1 > 2) == false", true},
            {"true || true", true},
            {"false || false", false},
            {"true || false", true},
            {"false || false", false},
        };

        for (Object[] tt : tests) {
            Result<RubyObject> r = testEval((String) tt[0]);
            checkError(r.err());
            testBooleanObject(r.value(), (Boolean) tt[1]);
        }
    }

    // go: evaluator.TestBangOperator
    @org.junit.jupiter.api.Order(4)
    @Test
    void testBangOperator() {
        Object[][] tests = {
            {"!true", false},
            {"!false", true},
            {"!5", false},
            {"!!true", true},
            {"!!false", false},
            {"!!5", true},
        };

        for (Object[] tt : tests) {
            Result<RubyObject> r = testEval((String) tt[0]);
            checkError(r.err());
            testBooleanObject(r.value(), (Boolean) tt[1]);
        }
    }

    // go: evaluator.TestConditionalExpression
    @org.junit.jupiter.api.Order(5)
    @Test
    void testConditionalExpression() {
        // expected: Integer, or null for Go nil
        Object[][] tests = {
            {"if true; 10; end", 10},
            {"if false; 10; end", null},
            {"if 1; 10; end", 10},
            {"if 1 < 2; 10; end", 10},
            {"if 1 > 2; 10; end", null},
            {"if 1 > 2; 10; else\n 20; end", 20},
            {"if 1 < 2; 10; else\n 20; end", 10},
            {"unless true; 10; end", null},
            {"unless false; 10; end", 10},
            {"unless 1; 10; end", null},
            {"unless 1 < 2; 10; end", null},
            {"unless 1 > 2; 10; end", 10},
            {"unless 1 > 2; 10; else\n 20; end", 10},
            {"unless 1 < 2; 10; else\n 20; end", 20},
        };

        for (Object[] tt : tests) {
            Result<RubyObject> r = testEval((String) tt[0]);
            checkError(r.err());
            if (tt[1] instanceof Integer integer) {
                testIntegerObject(r.value(), integer.longValue());
            } else {
                testNilObject(r.value());
            }
        }
    }

    // go: evaluator.TestReturnStatements
    @org.junit.jupiter.api.Order(6)
    @Test
    void testReturnStatements() {
        Object[][] tests = {
            {"return 10;", 10L},
            {"return 10; 9;", 10L},
            {"return 2 * 5; 9;", 10L},
            {"9; return 2 * 5; 9;", 10L},
            {"if 10 > 1\n\t\t\tif 10 > 1\n\t\t\t\treturn 10\n\t\t\tend\n\t\t\treturn 1\n\t\t  end", 10L},
        };

        for (Object[] tt : tests) {
            Result<RubyObject> r = testEval((String) tt[0]);
            checkError(r.err());
            testIntegerObject(r.value(), (Long) tt[1]);
        }
    }

    // go: evaluator.TestErrorHandling
    @org.junit.jupiter.api.Order(7)
    @Test
    void testErrorHandling() {
        String[][] tests = {
            {"5 + true;", "TypeError: Integer can't be coerced into Boolean"},
            {"5 + true; 5;", "TypeError: Integer can't be coerced into Boolean"},
            {"-true", "Exception: unknown operator: -BOOLEAN"},
            {"true + false;", "NoMethodError: undefined method `+' for true:TrueClass"},
            {"true + false + true + false;", "NoMethodError: undefined method `+' for true:TrueClass"},
            {"5; true + false; 5", "NoMethodError: undefined method `+' for true:TrueClass"},
            {"\"Hello\" - \"World\"", "NoMethodError: undefined method `-' for Hello:String"},
            {"if (10 > 1); true + false; end", "NoMethodError: undefined method `+' for true:TrueClass"},
            {"if (10 > 1); true + false; end", "NoMethodError: undefined method `+' for true:TrueClass"},
            {
                "\nif (10 > 1)\n\tif (10 > 1)\n\t\treturn true + false;\n\tend\n\treturn 1;\nend\n",
                "NoMethodError: undefined method `+' for true:TrueClass"
            },
            {"foobar", "NameError: undefined local variable or method `foobar' for main:Object"},
            {"Foobar", "NameError: uninitialized constant Foobar"},
            {
                "\n\t\t\tdef foo x, y\n\t\t\tend\n\n\t\t\tfoo 1\n\t\t\t",
                "ArgumentError: wrong number of arguments (given 1, expected 2)"
            },
        };

        for (String[] tt : tests) {
            Environment env = Objects.newEnvironment();
            env.set("self", mainSelf());
            Result<RubyObject> r = testEval(tt[0], env);

            if (r.err() == null) {
                fail("no error returned. got=" + typeName(r.value()));
            }

            Throwable root = cause(r.err());
            if (!(root instanceof RubyObject actual)) {
                // Go: t.Logf + t.FailNow
                fail("Error is not a RubyObject, got " + typeName(root));
                return;
            }

            testExceptionObject(actual, tt[1]);
        }
    }

    // go: evaluator.TestExceptionHandlingBlock
    @org.junit.jupiter.api.Order(8)
    @Test
    void testExceptionHandlingBlock() throws Exception {
        record Case(String input, Throwable err, RubyObject output) {}

        List<Case> tests = List.of(
                new Case("begin\n2\nend", null, integer(2)),
                new Case("\nbegin\n\t2\nrescue Exception => e\n\t4\nend", null, integer(2)),
                new Case("\nbegin\n\traise Exception\nend", Objects.newException("Exception"), null),
                new Case("\nbegin\n\traise Exception\nrescue Exception\n\t4\nend", null, integer(4)),
                new Case(
                        "\nbegin\n\traise Exception.new \"foo\"\nrescue Exception => e\n\te.to_s\nend",
                        null,
                        str("foo")),
                new Case("\nbegin\n\traise StandardError.new \"foo\"\nrescue\n\t5\nend", null, integer(5)),
                new Case(
                        "\nbegin\n\traise StandardError.new \"bar\"\nrescue => e\n\te.to_s\nend",
                        null,
                        str("bar")),
                new Case("\nbegin\n\traise Exception.new \"qux\"\nrescue\n\t3\nend", Objects.newException("qux"), null),
                new Case("\nbegin\n\traise StandardError.new \"qux\"\nrescue\n\t3\nend", null, integer(3)));

        for (Case tt : tests) {
            if (tt.err() == null) {
                sub("catched exception", () -> {
                    Environment env = Objects.newMainEnvironment();
                    Result<RubyObject> r = testEval(tt.input(), env);
                    checkError(r.err());

                    assertTrue(
                            deepEqual(tt.output(), r.value()),
                            () -> "Expected result to equal " + typeName(tt.output()) + " got " + typeName(r.value()));
                });
            } else {
                sub("uncaught exception", () -> {
                    Environment env = Objects.newMainEnvironment();
                    Result<RubyObject> r = testEval(tt.input(), env);
                    assertNull(r.value(), "expected result to be nil");

                    Throwable got = cause(r.err());
                    assertTrue(
                            deepEqual(tt.err(), got),
                            () -> "Expected err to equal " + typeName(tt.err()) + " got " + typeName(got));
                });
            }
        }
    }

    // go: evaluator.TestScopedIdentifierExpression
    @org.junit.jupiter.api.Order(9)
    @Test
    void testScopedIdentifierExpression() {
        RubyObject objectClassObject =
                Objects.newMainEnvironment().get("Object").orElse(null);
        RubyClassObject objectClass = (RubyClassObject) objectClassObject;

        record Case(String input, String expectedInspect, RubyClass expectedClass) {}

        List<Case> tests = new ArrayList<>();
        RubyObject[] expectedObjects = {
            Objects.newModule("B", null),
            Objects.newClass("B", objectClass, null),
            Objects.newClass("B", objectClass, null),
            Objects.newModule("B", null),
            Objects.newModule("C", null),
            Objects.newInteger(10),
            Objects.newInteger(13),
        };
        String[] inputs = {
            "\n\t\t\tmodule A\n\t\t\t\tmodule B\n\t\t\t\tend\n\t\t\tend\n\t\t\tA::B\n\t\t\t",
            "\n\t\t\tmodule A\n\t\t\t\tclass B\n\t\t\t\tend\n\t\t\tend\n\t\t\tA::B\n\t\t\t",
            "\n\t\t\tclass A\n\t\t\t\tclass B\n\t\t\t\tend\n\t\t\tend\n\t\t\tA::B\n\t\t\t",
            "\n\t\t\tclass A\n\t\t\t\tmodule B\n\t\t\t\tend\n\t\t\tend\n\t\t\tA::B\n\t\t\t",
            "\n\t\t\tmodule A\n\t\t\t\tmodule B\n\t\t\t\t\tmodule C\n\t\t\t\t\tend\n\t\t\t\tend\n\t\t\tend\n\t\t\tA::B::C\n\t\t\t",
            "\n\t\t\tmodule A\n\t\t\t\tTen = 10\n\t\t\tend\n\t\t\tA::Ten\n\t\t\t",
            "\n\t\t\tclass A\n\t\t\t\tdef bar\n\t\t\t\t\t13\n\t\t\t\tend\n\t\t\tend\n\t\t\tA.new::bar\n\t\t\t",
        };
        for (int i = 0; i < inputs.length; i++) {
            tests.add(new Case(inputs[i], expectedObjects[i].inspect(), expectedObjects[i].class_()));
        }

        for (Case tt : tests) {
            Environment env = Objects.newMainEnvironment();
            Result<RubyObject> r = testEval(tt.input(), env);
            checkError(r.err());

            String actual = r.value().inspect();

            assertEquals(tt.expectedInspect(), actual, "Expected eval return to equal");

            RubyClass cls = r.value().class_();
            assertTrue(deepEqual(tt.expectedClass(), cls), () -> "Expected eval return class to equal " + typeName(tt.expectedClass()) + " got " + typeName(cls));
        }
    }

    // go: evaluator.TestInstanceVariable
    @org.junit.jupiter.api.Order(10)
    @Test
    void testInstanceVariable() {
        // every case expects object.NIL (pointer identity)
        String[] inputs = {"\nclass X\n\t@foo\nend", "@foo"};

        for (String input : inputs) {
            Result<RubyObject> r = testEval(input, Objects.newMainEnvironment());
            checkError(r.err());

            assertSame(Objects.NIL, r.value(), "Expected result to equal NIL");
        }
    }

    // go: evaluator.TestAssignment
    @org.junit.jupiter.api.Order(11)
    @Test
    void testAssignment() throws Exception {
        sub("assign to hash", () -> {
            Object[][] tests = {
                {"return value for anonymous hash", "{:foo => 3}[:foo] = 5", 5},
                {"return value for hash variable", "x = {:foo => 3}; x[:foo] = 5", 5},
                {
                    "variable value after hash assignment",
                    "x = {:foo => 3}; x[:foo] = 5; x",
                    Map.of(":foo", "5")
                },
            };

            for (Object[] tt : tests) {
                Result<RubyObject> r = testEval((String) tt[1]);
                checkError(r.err());

                testObject(r.value(), tt[2]);
            }
        });
        sub("assign to local variable", () -> {
            Object[][] tests = {
                {"foo = 5", 5L},
                {"foo = 5; x = foo; x = 3; x", 3L},
                {"a = 5; a;", 5L},
                {"a = 5 * 5; a;", 25L},
                {"a = 5; b = a; b;", 5L},
                {"a = 5; b = a; c = a + b + 5; c;", 15L},
            };

            for (Object[] tt : tests) {
                Result<RubyObject> r = testEval((String) tt[0], Objects.newMainEnvironment());
                checkError(r.err());

                testIntegerObject(r.value(), (Long) tt[1]);
            }
        });
        sub("assign more than one value", () -> {
            Object[][] tests = {
                {"foo = 5, 4", List.of("5", "4")},
                {"foo = 5, 4; foo", List.of("5", "4")},
                {"@foo = 5, 6; @foo", List.of("5", "6")},
            };

            for (Object[] tt : tests) {
                Result<RubyObject> r = testEval((String) tt[0], Objects.newMainEnvironment());
                checkError(r.err());

                testObject(r.value(), tt[1]);
            }
        });
        sub("assign to InstanceVariable", () -> {
            Object[][] tests = {
                {"@foo = 5", 5L},
                {"@foo = 5; x = @foo; x = 3; x", 3L},
            };

            for (Object[] tt : tests) {
                Result<RubyObject> r = testEval((String) tt[0], Objects.newMainEnvironment());
                checkError(r.err());

                testIntegerObject(r.value(), (Long) tt[1]);
            }
        });
        sub("assign to array", () -> {
            record Case(String input, int size, List<RubyObject> elements) {}

            List<Case> tests = List.of(
                    new Case("x = [3]; x[0] = 5; x", 1, List.of(integer(5))),
                    new Case("x = []; x[0] = 5; x", 1, List.of(integer(5))),
                    new Case(
                            "x = [3]; x[3] = 5; x",
                            4,
                            List.of(integer(3), Objects.NIL, Objects.NIL, integer(5))));

            for (Case tt : tests) {
                Result<RubyObject> r = testEval(tt.input());
                checkError(r.err());

                Array array = assertInstanceOf(Array.class, r.value(), "Expected to eval to array");

                assertEquals(tt.size(), array.elements.size(), "Expected array size");

                assertTrue(
                        deepEqual(tt.elements(), array.elements),
                        () -> "Expected elements to equal " + tt.elements() + " got " + array.elements);
            }
        });
        sub("assign operator on local variable", () -> {
            Object[][] tests = {
                {"foo = 2; foo += 5", 7L},
                {"foo = 5; foo -= 3; foo", 2L},
            };

            for (Object[] tt : tests) {
                Result<RubyObject> r = testEval((String) tt[0], Objects.newMainEnvironment());
                checkError(r.err());

                testIntegerObject(r.value(), (Long) tt[1]);
            }
        });
    }

    static Stream<Arguments> multiAssignmentCases() {
        // output elements: Integer values; null stands for object.NIL
        return Stream.of(
                Arguments.of(
                        "evenly distributed sides",
                        "x, y, z = 1, 2, 3; [x, y, z]",
                        Arrays.asList(1, 2, 3)),
                Arguments.of(
                        "value side one less",
                        "x, y, z = 1, 2; [x, y, z]",
                        Arrays.asList(1, 2, null)),
                Arguments.of(
                        "value side two less",
                        "x, y, z = 1; [x, y, z]",
                        Arrays.asList(1, null, null)),
                Arguments.of(
                        "lhs with array index and instance var",
                        "x = []; x[0], y, @z = 1, 2, 3; [x[0], y, @z]",
                        Arrays.asList(1, 2, 3)),
                Arguments.of(
                        "lhs with global and const",
                        "$x, Y = 1, 2; [$x, Y]",
                        Arrays.asList(1, 2)));
    }

    // go: evaluator.TestMultiAssignment
    @org.junit.jupiter.api.Order(12)
    @ParameterizedTest(name = "{0}")
    @MethodSource("multiAssignmentCases")
    void testMultiAssignment(String name, String input, List<Integer> outputValues) {
        List<RubyObject> elements = new ArrayList<>();
        for (Integer v : outputValues) {
            elements.add(v == null ? Objects.NIL : integer(v));
        }
        Array output = arr(elements);

        Result<RubyObject> r = testEval(input, Objects.newMainEnvironment());
        checkError(r.err());

        assertTrue(
                deepEqual(output, r.value()),
                () -> "Expected result to equal " + output.inspect() + " got " + r.value().inspect());
    }

    // go: evaluator.TestGlobalAssignmentExpression
    @org.junit.jupiter.api.Order(13)
    @Test
    void testGlobalAssignmentExpression() throws Exception {
        sub("assignments", () -> {
            Object[][] tests = {
                {"$a = 5; $a;", 5L},
                {"$a = 5 * 5; $a;", 25L},
                {"$a = 5; $b = $a; $b;", 5L},
                {"$a = 5; $b = $a; $c = $a + $b + 5; $c;", 15L},
            };

            for (Object[] tt : tests) {
                sub((String) tt[0], () -> {
                    Result<RubyObject> r = testEval((String) tt[0]);
                    checkError(r.err());
                    testIntegerObject(r.value(), (Long) tt[1]);
                });
            }
        });
        sub("set as global", () -> {
            String input = "$Foo = 3";

            Environment outer = Objects.newEnvironment();
            Environment env = Objects.newEnclosedEnvironment(outer);
            Result<RubyObject> r = testEval(input, env);
            checkError(r.err());

            assertTrue(outer.get("$Foo").isPresent(), "Expected $FOO to be set in outer env, was not");

            assertTrue(env.clone().get("$Foo").isEmpty(), "Expected $FOO not to be set in inner env");
        });
    }

    // go: evaluator.TestModuleObject
    @org.junit.jupiter.api.Order(14)
    @Test
    void testModuleObject() throws Exception {
        sub("module definition", () -> {
            record Case(String input, String expectedName, Map<String, String> expectedMethods, RubyObject expectedReturn) {}

            List<Case> tests = List.of(
                    new Case(
                            "module Foo\n\t\t\t\tdef a\n\t\t\t\t\"foo\"\n\t\t\t\tend\n\t\t\t\tend",
                            "Foo",
                            Map.of("a", "fn() {\nfoo\n}"),
                            sym("a")),
                    new Case("module Foo\n\t\t\t\t3\n\t\t\t\tend", "Foo", Map.of(), integer(3)),
                    new Case("module Foo\n\t\t\t\tend", "Foo", Map.of(), Objects.NIL));

            for (Case tt : tests) {
                Environment env = Objects.newEnvironment();
                env.set("self", mainSelf());
                Result<RubyObject> r = testEval(tt.input(), env);
                checkError(r.err());

                assertTrue(
                        deepEqual(r.value(), tt.expectedReturn()),
                        () -> "Expected return object to equal " + typeName(tt.expectedReturn()) + " got " + typeName(r.value()));

                Optional<RubyObject> module = env.get(tt.expectedName());
                assertTrue(module.isPresent(), "Expected module to exist in env");

                Map<String, String> actualMethods = functionMethods(module.get().class_().methods());

                assertEquals(tt.expectedMethods(), actualMethods, "Expected module methods to equal");
            }
        });
        sub("self after module definition", () -> {
            String input = "\n\t\tmodule Foo\n\t\t\tdef a\n\t\t\t\t\"foo\"\n\t\t\tend\n\t\tend\n\t\t";

            Self main = mainSelf();
            Environment env = Objects.newEnvironment();
            env.set("self", main);
            Result<RubyObject> r = testEval(input, env);
            checkError(r.err());

            Optional<RubyObject> self = env.get("self");
            assertTrue(self.isPresent(), "Expected self in the env");

            assertTrue(deepEqual(main, self.get()), "Expected self to equal main");
        });
        sub("module as open classes", () -> {
            String input =
                    "module Foo\n\t\t\t\tdef a\n\t\t\t\t\t\"foo\"\n\t\t\t\tend\n\t\t\tend\n\t\t\tmodule Foo\n\t\t\t\tdef b\n\t\t\t\t\t\"bar\"\n\t\t\t\tend\n\t\t\tend\n\t\t\t";
            Environment env = Objects.newEnvironment();
            env.set("self", mainSelf());
            Result<RubyObject> r = testEval(input, env);
            checkError(r.err());

            Optional<RubyObject> module = env.get("Foo");
            assertTrue(module.isPresent(), "Expected module to exist in env");

            Map<String, String> actualMethods = functionMethods(module.get().class_().methods());

            Map<String, String> expectedMethods = Map.of(
                    "a", "fn() {\nfoo\n}",
                    "b", "fn() {\nbar\n}");

            assertEquals(expectedMethods, actualMethods, "Expected module methods to equal");
        });
    }

    // go: evaluator.TestClassObject
    @org.junit.jupiter.api.Order(15)
    @Test
    void testClassObject() {
        record Case(
                String input,
                String expectedName,
                String expectedSuperclass,
                Map<String, String> expectedMethods,
                RubyObject expectedReturn) {}

        List<Case> tests = List.of(
                new Case(
                        "class Foo\n\t\t\t\tdef a\n\t\t\t\t\t\"foo\"\n\t\t\t\tend\n\t\t\tend",
                        "Foo",
                        "Object",
                        Map.of("a", "fn() {\nfoo\n}"),
                        sym("a")),
                new Case("class Foo\n\t\t\t\t3\n\t\t\tend", "Foo", "Object", Map.of(), integer(3)),
                new Case("class Foo\n\t\t\tend", "Foo", "Object", Map.of(), Objects.NIL),
                new Case("class Foo < BasicObject\n\t\t\tend", "Foo", "BasicObject", Map.of(), Objects.NIL));

        for (Case tt : tests) {
            Environment env = Objects.newMainEnvironment();
            Result<RubyObject> r = testEval(tt.input(), env);
            checkError(r.err());

            assertTrue(
                    deepEqual(r.value(), tt.expectedReturn()),
                    () -> "Expected return object to equal " + typeName(tt.expectedReturn()) + " got " + typeName(r.value()));

            Optional<RubyObject> clazz = env.get(tt.expectedName());
            assertTrue(clazz.isPresent(), "Expected class to exist in env");

            RubyClassObject classClass = assertInstanceOf(
                    RubyClassObject.class, clazz.get(), "Expected class to be a object.RubyClassObject");

            RubyClassObject superClass = (RubyClassObject) classClass.superClass();

            assertEquals(tt.expectedSuperclass(), superClass.inspect(), "Expected superclass");

            Map<String, String> actualMethods = functionMethods(classClass.methods());

            assertEquals(tt.expectedMethods(), actualMethods, "Expected class methods to equal");
        }
    }

    // go: evaluator.TestFunctionObject
    @org.junit.jupiter.api.Order(16)
    @Test
    void testFunctionObject() throws Exception {
        record FuncParam(String name, RubyObject defaultValue) {}

        sub("methods without receiver", () -> {
            record Case(String input, List<FuncParam> expectedParameters, String expectedBody) {}

            List<Case> tests = List.of(
                    new Case("def foo x; x + 2; end", List.of(new FuncParam("x", null)), "(x + 2)"),
                    new Case("def foo\n\t\t\t\t2\n\t\t\t\tend", List.of(), "2"),
                    new Case("def foo; 2; end", List.of(), "2"),
                    new Case("def foo x = 4; 2; end", List.of(new FuncParam("x", integer(4))), "2"));

            for (Case tt : tests) {
                Environment env = Objects.newEnvironment();
                env.set("self", mainSelf());
                Result<RubyObject> r = testEval(tt.input(), env);
                checkError(r.err());
                Symbol symbol = assertInstanceOf(Symbol.class, r.value(), "object is not Symbol");
                assertEquals("foo", symbol.value, "Expected returned symbol to have value \"foo\"");

                RubyObject self = env.get("self").orElse(null);
                Optional<RubyMethod> method = self.class_().methods().get("foo");
                assertTrue(method.isPresent(), "Expected function to be added to self");
                Function fn = assertInstanceOf(Function.class, method.get(), "self method is not Function");

                assertEquals(
                        tt.expectedParameters().size(),
                        fn.parameters.size(),
                        "function has wrong parameters. Parameters=" + fn.parameters);

                for (int i = 0; i < fn.parameters.size(); i++) {
                    FunctionParameter param = fn.parameters.get(i);
                    FuncParam testParam = tt.expectedParameters().get(i);
                    assertEquals(
                            testParam.name(),
                            param.name,
                            "Expected parameter " + (i + 1) + " to have name \"" + testParam.name() + "\"");
                    assertTrue(
                            deepEqual(testParam.defaultValue(), param.default_),
                            "Expected parameter " + (i + 1) + " to have default " + typeName(testParam.defaultValue()));
                }

                assertEquals(tt.expectedBody(), fn.body.toString(), "body is wrong");
            }
        });
        sub("methods with variable receiver", () -> {
            Environment env = Objects.newEnvironment();
            env.set("self", mainSelf());
            String input = "a = \"foo\"\ndef a.truth\n\t42\nend\n";

            Result<RubyObject> r = testEval(input, env);
            checkError(r.err());

            Optional<RubyObject> a = env.get("a");
            assertTrue(a.isPresent(), "Expected env to have 'a'");

            Optional<RubyMethod> method = a.get().class_().methods().get("truth");
            assertTrue(method.isPresent(), "Expected function to be added to 'a'");
            assertInstanceOf(Function.class, method.get(), "method is not Function");
        });
        sub("methods with const receiver", () -> {
            Environment env = Objects.newMainEnvironment();
            env.set("self", mainSelf());
            String input = "class A\nend\n\ndef A.truth\n\t42\nend\n";

            Result<RubyObject> r = testEval(input, env);
            checkError(r.err());

            Optional<RubyObject> a = env.get("A");
            assertTrue(a.isPresent(), "Expected env to have 'A'");

            Optional<RubyMethod> method = a.get().class_().methods().get("truth");
            assertTrue(method.isPresent(), "Expected function to be added to 'A'");
            assertInstanceOf(Function.class, method.get(), "method is not Function");
        });
        sub("methods with self in main", () -> {
            Environment env = Objects.newEnvironment();
            env.set("self", mainSelf());
            String input = "\ndef self.truth\n\t42\nend\n";

            Result<RubyObject> r = testEval(input, env);
            checkError(r.err());

            RubyObject self = env.get("self").orElse(null);

            Optional<RubyMethod> method = self.class_().methods().get("truth");
            assertTrue(method.isPresent(), "Expected function to be added to 'main'");
            assertInstanceOf(Function.class, method.get(), "method is not Function");
        });
        sub("methods with self in class", () -> {
            Environment env = Objects.newMainEnvironment();
            String input = "\nclass A\n\tdef self.truth\n\t\t42\n\tend\nend\n";

            Result<RubyObject> r = testEval(input, env);
            checkError(r.err());

            Optional<RubyObject> a = env.get("A");
            assertTrue(a.isPresent(), "Expected env to have 'A'");

            Optional<RubyMethod> method = a.get().class_().methods().get("truth");
            assertTrue(method.isPresent(), "Expected function to be added to 'A'");
            assertInstanceOf(Function.class, method.get(), "method is not Function");
        });
    }

    // go: evaluator.TestFunctionApplication
    @org.junit.jupiter.api.Order(17)
    @Test
    void testFunctionApplication() {
        Object[][] tests = {
            {"def identity x; x; end; identity(5);", 5L},
            {"def identity x; return x; end; identity(5);", 5L},
            {"def double x; x * 2; end; double(5);", 10L},
            {"def add x, y; x + y; end; add(5, 5);", 10L},
            {"def add x, y; x + y; end; add(5 + 5, add(5, 5));", 20L},
            {"def double x; x * 2; end; double 5;", 10L},
            {"def identity x; x; end; identity 5;", 5L},
            {"def foo; 3; end; foo;", 3L},
        };

        for (Object[] tt : tests) {
            Environment env = Objects.newEnvironment();
            env.set("self", mainSelf());
            Result<RubyObject> r = testEval((String) tt[0], env);
            checkError(r.err());
            testIntegerObject(r.value(), (Long) tt[1]);
        }
    }

    // go: evaluator.TestGlobalLiteral
    @org.junit.jupiter.api.Order(18)
    @Test
    void testGlobalLiteral() {
        String input = "$foo = 'bar'; $foo";

        Result<RubyObject> r = testEval(input);
        checkError(r.err());
        String_ s = assertInstanceOf(String_.class, r.value(), "object is not String");

        assertEquals("bar", s.value, "String has wrong value");
    }

    // go: evaluator.TestStringLiteral
    @org.junit.jupiter.api.Order(19)
    @Test
    void testStringLiteral() {
        String input = "\"Hello World!\"";

        Result<RubyObject> r = testEval(input);
        checkError(r.err());
        String_ s = assertInstanceOf(String_.class, r.value(), "object is not String");

        assertEquals("Hello World!", s.value, "String has wrong value");
    }

    // go: evaluator.TestStringConcatenation
    @org.junit.jupiter.api.Order(20)
    @Test
    void testStringConcatenation() {
        String input = "\"Hello\" + \" \" + \"World!\"";

        Result<RubyObject> r = testEval(input);
        checkError(r.err());
        String_ s = assertInstanceOf(String_.class, r.value(), "object is not String");

        assertEquals("Hello World!", s.value, "String has wrong value");
    }

    // go: evaluator.TestSymbolLiteral
    @org.junit.jupiter.api.Order(21)
    @Test
    void testSymbolLiteral() {
        String input = ":foobar;";

        Result<RubyObject> r = testEval(input);
        checkError(r.err());
        Symbol s = assertInstanceOf(Symbol.class, r.value(), "object is not Symbol");

        assertEquals("foobar", s.value, "Symbol has wrong value");
    }

    // go: evaluator.TestMethodCalls
    @org.junit.jupiter.api.Order(22)
    @Test
    void testMethodCalls() {
        String input = "x = 2; x.foo :bar";

        Result<RubyObject> r = testEval(input);

        assertNotNull(r.err(), "Expected error, got " + typeName(r.value()));
    }

    // go: evaluator.TestArrayLiterals
    @org.junit.jupiter.api.Order(23)
    @Test
    void testArrayLiterals() {
        String input = "[1, 2 * 2, 3 + 3]";
        Result<RubyObject> r = testEval(input);
        checkError(r.err());

        Array result = assertInstanceOf(Array.class, r.value(), "object is not Array");
        assertEquals(3, result.elements.size(), "array has wrong num of elements");
        testIntegerObject(result.elements.get(0), 1);
        testIntegerObject(result.elements.get(1), 4);
        testIntegerObject(result.elements.get(2), 6);
    }

    // go: evaluator.TestArrayIndexExpressions
    @org.junit.jupiter.api.Order(24)
    @Test
    void testArrayIndexExpressions() {
        // expected: Integer, or null for Go nil
        Object[][] tests = {
            {"[1, 2, 3][0]", 1},
            {"[1, 2, 3][1]", 2},
            {"[1, 2, 3][2]", 3},
            {"i = 0; [1][i];", 1},
            {"[1, 2, 3][1 + 1];", 3},
            {"myArray = [1, 2, 3]; myArray[2];", 3},
            {"myArray = [1, 2, 3]; myArray[0] + myArray[1] + myArray[2];", 6},
            {"myArray = [1, 2, 3]; i = myArray[0]; myArray[i]", 2},
            {"[1, 2, 3][3]", null},
            {"[1, 2, 3][-1]", 3},
            {"[1, 2, 3][-2]", 2},
            {"[1, 2, 3][-3]", 1},
            {"[1, 2, 3][-4]", null},
        };

        for (Object[] tt : tests) {
            Result<RubyObject> r = testEval((String) tt[0]);
            checkError(r.err());
            if (tt[1] instanceof Integer integer) {
                testIntegerObject(r.value(), integer.longValue());
            } else {
                testNilObject(r.value());
            }
        }
    }

    // go: evaluator.TestNilExpression
    @org.junit.jupiter.api.Order(25)
    @Test
    void testNilExpression() {
        String input = "nil";
        Result<RubyObject> r = testEval(input);
        checkError(r.err());
        testNilObject(r.value());
    }

    // go: evaluator.TestSelfExpression
    @org.junit.jupiter.api.Order(26)
    @Test
    void testSelfExpression() {
        String input = "self";

        Environment env = Objects.newMainEnvironment();
        Self s = new Self();
        s.rubyObject = integer(3);
        s.name = "3";
        env.set("self", s);
        Result<RubyObject> r = testEval(input, env);
        checkError(r.err());

        Self self = assertInstanceOf(Self.class, r.value(), "Expected evaluated object to be object.Self");

        testIntegerObject(self.rubyObject, 3);
    }

    // go: evaluator.TestHashLiteral
    @org.junit.jupiter.api.Order(27)
    @Test
    void testHashLiteral() {
        String input = "{\"foo\" => 42, :bar => 2, true => false, nil => true, 2 => 2}";

        Environment env = Objects.newMainEnvironment();
        Result<RubyObject> r = testEval(input, env);
        checkError(r.err());

        Hash hash = assertInstanceOf(Hash.class, r.value(), "Expected evaluated object to be *object.Hash");

        Map<String, RubyObject> expected = new LinkedHashMap<>();
        expected.put("foo", integer(42));
        expected.put(":bar", integer(2));
        expected.put("true", Objects.FALSE);
        expected.put("nil", Objects.TRUE);
        expected.put("2", integer(2));

        Map<String, RubyObject> actual = new LinkedHashMap<>();
        for (Map.Entry<RubyObject, RubyObject> e : hash.map().entrySet()) {
            actual.put(e.getKey().inspect(), e.getValue());
        }

        assertTrue(deepEqual(expected, actual), () -> "Expected hash to equal " + expected + " got " + actual);
    }

    // go: evaluator.TestHashIndexExpressions
    @org.junit.jupiter.api.Order(28)
    @Test
    void testHashIndexExpressions() {
        // expected: Integer, or null for Go nil
        Object[][] tests = {
            {"{'foo' => 1, 'bar' => 2, 'qux' => 3}['foo']", 1},
            {"{'foo' => 1, 'bar' => 2, 'qux' => 3}['bar']", 2},
            {"{'foo' => 1, 'bar' => 2, 'qux' => 3}['qux']", 3},
            {"i = 'foo'; {'foo'=>1}[i];", 1},
            {"{1=>1, 2=>2, 3=>3}[1 + 1];", 2},
            {"myHash = {1=>1, 2=>2, 3=>3}; myHash[2];", 2},
            {"myHash = {0=>1, 1=>2, 2=>3}; myHash[0] + myHash[1] + myHash[2];", 6},
            {"myHash = {0=>1, 1=>2, 2=>3}; i = myHash[0]; myHash[i]", 2},
            {"{0=>1, 1=>2, 2=>3}[3]", null},
            {"{0=>1, 1=>2, 2=>3}[-1]", null},
            {"{:foo => 1, :bar => 2, :qux => 3}[:qux]", 3},
            {"{'foo' =>1, true => 2, false => 3}[true]", 2},
            {"{nil =>1, :qux => 2, 3=>3}[nil]", 1},
        };

        for (Object[] tt : tests) {
            Result<RubyObject> r = testEval((String) tt[0]);
            checkError(r.err());
            if (tt[1] instanceof Integer integer) {
                testIntegerObject(r.value(), integer.longValue());
            } else {
                testNilObject(r.value());
            }
        }
    }

    // go: evaluator.TestKeyword__File__
    @org.junit.jupiter.api.Order(29)
    @Test
    void testKeyword__File__() throws Exception {
        String input = "__FILE__";

        Environment env = Objects.newEnvironment();
        Program program;
        try {
            program = Parsers.parseFile(new FileSet(), "some_file.rb", input, new Mode(0));
        } catch (Errors e) {
            fail("Expected no error, got " + typeName(e) + ":" + e.getMessage());
            return;
        }
        Result<RubyObject> r = call(() -> Evaluators.eval(program, env));
        checkError(r.err());

        String_ s = assertInstanceOf(String_.class, r.value(), "Expected evaluated to be *object.String");

        String expected = "some_file.rb";

        assertEquals(expected, s.value, "Expected __FILE__ to equal \"" + expected + "\"");
    }

    // ------------------------------------------------------------------
    // reflect.DeepEqual
    // ------------------------------------------------------------------

    /** reflect.DeepEqual: fields recursively, lists/maps/arrays elementwise, never `equals` on objects. */
    static boolean deepEqual(Object a, Object b) {
        return deepEq(a, b, new IdentityHashMap<>());
    }

    private static boolean isFunc(Object o) {
        Class<?> c = o.getClass();
        return c.isSynthetic() || c.isHidden();
    }

    private static boolean isJdk(Class<?> c) {
        return c.getName().startsWith("java.");
    }

    private static boolean eqStr(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    private static boolean deepEq(Object a, Object b, IdentityHashMap<Object, List<Object>> seen) {
        if (a == null || b == null) {
            return a == b;
        }
        if (isFunc(a) || isFunc(b)) {
            return false; // Go: non-nil funcs are never deeply equal
        }
        if (a == b) {
            return true;
        }
        List<Object> prior = seen.computeIfAbsent(a, k -> new ArrayList<>());
        for (Object p : prior) {
            if (p == b) {
                return true; // cycle already being compared
            }
        }
        prior.add(b);
        Class<?> ca = a.getClass();
        Class<?> cb = b.getClass();
        if (a instanceof String || a instanceof Number || a instanceof Boolean || a instanceof Character
                || a instanceof Enum<?> || a instanceof Class<?>) {
            return a.equals(b);
        }
        if (a instanceof Optional<?> oa) {
            return b instanceof Optional<?> ob && deepEq(oa.orElse(null), ob.orElse(null), seen);
        }
        if (ca.isArray()) {
            if (!cb.isArray()) {
                return false;
            }
            int n = java.lang.reflect.Array.getLength(a);
            if (n != java.lang.reflect.Array.getLength(b)) {
                return false;
            }
            for (int i = 0; i < n; i++) {
                if (!deepEq(java.lang.reflect.Array.get(a, i), java.lang.reflect.Array.get(b, i), seen)) {
                    return false;
                }
            }
            return true;
        }
        if (a instanceof List<?> la) {
            if (!(b instanceof List<?> lb) || la.size() != lb.size()) {
                return false;
            }
            if ((!isJdk(ca) || !isJdk(cb)) && ca != cb) {
                return false;
            }
            for (int i = 0; i < la.size(); i++) {
                if (!deepEq(la.get(i), lb.get(i), seen)) {
                    return false;
                }
            }
            return true;
        }
        if (a instanceof Map<?, ?> ma) {
            if (!(b instanceof Map<?, ?> mb) || ma.size() != mb.size()) {
                return false;
            }
            for (Map.Entry<?, ?> e : ma.entrySet()) {
                if (!mb.containsKey(e.getKey())) {
                    return false;
                }
                if (!deepEq(e.getValue(), mb.get(e.getKey()), seen)) {
                    return false;
                }
            }
            return true;
        }
        if (ca != cb) {
            return false;
        }
        try {
            if (ca.isRecord()) {
                for (RecordComponent rc : ca.getRecordComponents()) {
                    java.lang.reflect.Method acc = rc.getAccessor();
                    acc.setAccessible(true);
                    if (!deepEq(acc.invoke(a), acc.invoke(b), seen)) {
                        return false;
                    }
                }
                return true;
            }
            Class<?> stop = Object.class;
            if (a instanceof Throwable ta) {
                stop = Throwable.class;
                if (!(a instanceof RubyObject)) {
                    // plain Go error: type, message and cause
                    Throwable tb = (Throwable) b;
                    if (!eqStr(ta.getMessage(), tb.getMessage())
                            || !deepEq(ta.getCause(), tb.getCause(), seen)) {
                        return false;
                    }
                }
            }
            if (isJdk(ca)) {
                return a.equals(b);
            }
            for (Class<?> c = ca; c != null && c != stop; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) || f.isSynthetic()) {
                        continue;
                    }
                    f.setAccessible(true);
                    if (!deepEq(f.get(a), f.get(b), seen)) {
                        return false;
                    }
                }
            }
            return true;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
