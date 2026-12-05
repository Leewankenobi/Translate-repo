package evaluator;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.DynamicContainer.dynamicContainer;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import object.Array;
import object.Boolean_;
import object.Environment;
import object.Exception_;
import object.Function;
import object.Hash;
import object.Integer_;
import object.ObjectPackage;
import object.Object_;
import object.RubyClass;
import object.RubyClassObject;
import object.RubyMethod;
import object.RubyObject;
import object.Self;
import object.String_;
import object.Symbol;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import parser.ParserPackage;

class EvaluatorTest {

    // ======== shared helpers (no Go counterpart) ========

    /** Go {@code (RubyObject, error)} result: {@code err} is the thrown RuntimeException, else null. */
    record Evaluated(RubyObject obj, Throwable err) {}

    /** Go {@code reflect.DeepEqual}: structural comparison (pointer structs have no equals). */
    static boolean deepEqual(Object a, Object b) {
        return deepEqual(a, b, new IdentityHashMap<>());
    }

    private static boolean deepEqual(Object a, Object b, IdentityHashMap<Object, IdentityHashMap<Object, Boolean>> seen) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a instanceof List<?> la) {
            if (!(b instanceof List<?> lb) || la.size() != lb.size()) return false;
            for (int i = 0; i < la.size(); i++) {
                if (!deepEqual(la.get(i), lb.get(i), seen)) return false;
            }
            return true;
        }
        if (a instanceof Map<?, ?> ma) {
            if (!(b instanceof Map<?, ?> mb) || ma.size() != mb.size()) return false;
            for (Map.Entry<?, ?> e : ma.entrySet()) {
                if (!mb.containsKey(e.getKey())) return false;
                if (!deepEqual(e.getValue(), mb.get(e.getKey()), seen)) return false;
            }
            return true;
        }
        if (a.getClass() != b.getClass()) return false;
        if (a instanceof String || a instanceof Number || a instanceof Boolean || a instanceof Character) {
            return a.equals(b);
        }
        if (a.getClass().isHidden() || a.getClass().getName().contains("$$Lambda")) {
            return false; // Go: non-nil funcs are never deeply equal
        }
        if (seen.computeIfAbsent(a, k -> new IdentityHashMap<>()).put(b, Boolean.TRUE) != null) return true;
        if (a instanceof Optional<?> oa) {
            Optional<?> ob = (Optional<?>) b;
            return oa.isPresent() == ob.isPresent() && (oa.isEmpty() || deepEqual(oa.get(), ob.get(), seen));
        }
        if (a.getClass().isArray()) {
            int n = java.lang.reflect.Array.getLength(a);
            if (n != java.lang.reflect.Array.getLength(b)) return false;
            for (int i = 0; i < n; i++) {
                if (!deepEqual(java.lang.reflect.Array.get(a, i), java.lang.reflect.Array.get(b, i), seen)) return false;
            }
            return true;
        }
        if (a instanceof Throwable ta && ta.getClass().getName().startsWith("java.")) {
            Throwable tb = (Throwable) b;
            return java.util.Objects.equals(ta.getMessage(), tb.getMessage())
                && deepEqual(ta.getCause(), tb.getCause(), seen);
        }
        if (a.getClass().getName().startsWith("java.")) return a.equals(b);
        try {
            for (Class<?> c = a.getClass(); c != null && c != Object.class && c != RuntimeException.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    if (!deepEqual(f.get(a), f.get(b), seen)) return false;
                }
            }
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
        return true;
    }

    /** Go {@code errors.Cause}: follows the cause chain to the innermost error (null stays null). */
    static Throwable errorsCause(Throwable err) {
        while (err != null) {
            Throwable next;
            if (err instanceof stackError se) {
                next = se.cause();
            } else {
                next = err.getCause();
            }
            if (next == null || next == err) break;
            err = next;
        }
        return err;
    }

    /** Go {@code len(s)} of a possibly nil slice. */
    static int len(List<?> l) {
        return l == null ? 0 : l.size();
    }

    /** Go {@code &Integer{Value: v}} literal. */
    static Integer_ integer(long v) {
        Integer_ o = new Integer_();
        o.value = v;
        return o;
    }

    /** Go {@code &String{Value: v}} literal. */
    static String_ str(String v) {
        String_ o = new String_();
        o.value = v;
        return o;
    }

    /** Go {@code &Symbol{Value: v}} literal. */
    static Symbol sym(String v) {
        Symbol o = new Symbol();
        o.value = v;
        return o;
    }

    /** Go {@code &Array{Elements: …}} literal. */
    static Array arrayOf(RubyObject... elements) {
        Array o = new Array();
        o.elements = new ArrayList<>(Arrays.asList(elements));
        return o;
    }

    /** Go {@code &object.Self{RubyObject: &object.Object{}, Name: "main"}}. */
    static Self mainSelf() {
        return selfOf(new Object_(), "main");
    }

    static Self selfOf(RubyObject obj, String name) {
        Self s = new Self();
        s.rubyObject = obj;
        s.name = name;
        return s;
    }

    /** Go {@code env.Set("self", &Self{…main})} on a fresh {@code object.NewEnvironment()}. */
    static Environment mainSelfEnv() {
        Environment env = ObjectPackage.newEnvironment();
        env.set("self", mainSelf());
        return env;
    }

    /** Go {@code methods := X.Class().Methods().GetAll()} reduced to the String() of every *object.Function. */
    static Map<String, String> functionMethods(RubyClass class_) {
        Map<String, String> actualMethods = new HashMap<>();
        Map<String, RubyMethod> methods = class_.methods().getAll();
        for (Map.Entry<String, RubyMethod> e : methods.entrySet()) {
            if (e.getValue() instanceof Function function) {
                actualMethods.put(e.getKey(), function.string());
            }
        }
        return actualMethods;
    }

    // ======== tests ========

    // go: evaluator.TestEvalComment
    @org.junit.jupiter.api.Order(1)
    @Test
    void TestEvalComment() {
        String input = "5 # five";

        Evaluated r = testEval(input);
        checkError(r.err());

        long expected = 5;
        testIntegerObject(r.obj(), expected);
    }

    // go: evaluator.TestEvalIntegerExpression
    @org.junit.jupiter.api.Order(2)
    @Test
    void TestEvalIntegerExpression() {
        record Case(String input, long expected) {}
        Case[] tests = {
            new Case("5", 5),
            new Case("10", 10),
            new Case("-5", -5),
            new Case("-10", -10),
            new Case("5 + 5 + 5 + 5 - 10", 10),
            new Case("2 * 2 * 2 * 2 * 2", 32),
            new Case("-50 + 100 + -50", 0),
            new Case("5 * 2 + 10", 20),
            new Case("5 + 2 * 10", 25),
            new Case("20 + 2 * -10", 0),
            new Case("50 / 2 * 2 + 10", 60),
            new Case("2 * (5 + 10)", 30),
            new Case("3 * 3 * 3 + 10", 37),
            new Case("3 * (3 * 3) + 10", 37),
            new Case("(5 + 10 * 2 + 15 / 3) * 2 + -10", 50),
            new Case("5 % 2", 1),
        };

        for (Case tt : tests) {
            Evaluated r = testEval(tt.input(), ObjectPackage.newMainEnvironment());
            checkError(r.err());
            testIntegerObject(r.obj(), tt.expected());
        }
    }

    // go: evaluator.TestEvalBooleanExpression
    @org.junit.jupiter.api.Order(3)
    @Test
    void TestEvalBooleanExpression() {
        record Case(String input, boolean expected) {}
        Case[] tests = {
            new Case("true", true),
            new Case("false", false),
            new Case("1 < 2", true),
            new Case("1 > 2", false),
            new Case("1 < 1", false),
            new Case("1 > 1", false),
            new Case("1 == 1", true),
            new Case("1 != 1", false),
            new Case("1 == 2", false),
            new Case("1 != 2", true),
            new Case("true == true", true),
            new Case("false == false", true),
            new Case("true == false", false),
            new Case("true != false", true),
            new Case("false != true", true),
            new Case("(1 < 2) == true", true),
            new Case("(1 < 2) == false", false),
            new Case("(1 > 2) == true", false),
            new Case("(1 > 2) == false", true),
            new Case("true || true", true),
            new Case("false || false", false),
            new Case("true || false", true),
            new Case("false || false", false),
        };

        for (Case tt : tests) {
            Evaluated r = testEval(tt.input());
            checkError(r.err());
            testBooleanObject(r.obj(), tt.expected());
        }
    }

    // go: evaluator.TestBangOperator
    @org.junit.jupiter.api.Order(4)
    @Test
    void TestBangOperator() {
        record Case(String input, boolean expected) {}
        Case[] tests = {
            new Case("!true", false),
            new Case("!false", true),
            new Case("!5", false),
            new Case("!!true", true),
            new Case("!!false", false),
            new Case("!!5", true),
        };

        for (Case tt : tests) {
            Evaluated r = testEval(tt.input());
            checkError(r.err());
            testBooleanObject(r.obj(), tt.expected());
        }
    }

    // go: evaluator.TestConditionalExpression
    @org.junit.jupiter.api.Order(5)
    @Test
    void TestConditionalExpression() {
        record Case(String input, Object expected) {}
        Case[] tests = {
            new Case("if true; 10; end", 10),
            new Case("if false; 10; end", null),
            new Case("if 1; 10; end", 10),
            new Case("if 1 < 2; 10; end", 10),
            new Case("if 1 > 2; 10; end", null),
            new Case("if 1 > 2; 10; else\n 20; end", 20),
            new Case("if 1 < 2; 10; else\n 20; end", 10),
            new Case("unless true; 10; end", null),
            new Case("unless false; 10; end", 10),
            new Case("unless 1; 10; end", null),
            new Case("unless 1 < 2; 10; end", null),
            new Case("unless 1 > 2; 10; end", 10),
            new Case("unless 1 > 2; 10; else\n 20; end", 10),
            new Case("unless 1 < 2; 10; else\n 20; end", 20),
        };

        for (Case tt : tests) {
            Evaluated r = testEval(tt.input());
            checkError(r.err());
            if (tt.expected() instanceof Integer integer) {
                testIntegerObject(r.obj(), integer.longValue());
            } else {
                testNilObject(r.obj());
            }
        }
    }

    // go: evaluator.TestReturnStatements
    @org.junit.jupiter.api.Order(6)
    @Test
    void TestReturnStatements() {
        record Case(String input, long expected) {}
        Case[] tests = {
            new Case("return 10;", 10),
            new Case("return 10; 9;", 10),
            new Case("return 2 * 5; 9;", 10),
            new Case("9; return 2 * 5; 9;", 10),
            new Case(
                "if 10 > 1\n"
                    + "\t\t\tif 10 > 1\n"
                    + "\t\t\t\treturn 10\n"
                    + "\t\t\tend\n"
                    + "\t\t\treturn 1\n"
                    + "\t\t  end",
                10),
        };

        for (Case tt : tests) {
            Evaluated r = testEval(tt.input());
            checkError(r.err());
            testIntegerObject(r.obj(), tt.expected());
        }
    }

    // go: evaluator.TestErrorHandling
    @org.junit.jupiter.api.Order(7)
    @Test
    void TestErrorHandling() {
        record Case(String input, String expectedMessage) {}
        Case[] tests = {
            new Case("5 + true;", "TypeError: Integer can't be coerced into Boolean"),
            new Case("5 + true; 5;", "TypeError: Integer can't be coerced into Boolean"),
            new Case("-true", "Exception: unknown operator: -BOOLEAN"),
            new Case("true + false;", "NoMethodError: undefined method `+' for true:TrueClass"),
            new Case("true + false + true + false;", "NoMethodError: undefined method `+' for true:TrueClass"),
            new Case("5; true + false; 5", "NoMethodError: undefined method `+' for true:TrueClass"),
            new Case("\"Hello\" - \"World\"", "NoMethodError: undefined method `-' for Hello:String"),
            new Case("if (10 > 1); true + false; end", "NoMethodError: undefined method `+' for true:TrueClass"),
            new Case("if (10 > 1); true + false; end", "NoMethodError: undefined method `+' for true:TrueClass"),
            new Case(
                "\nif (10 > 1)\n\tif (10 > 1)\n\t\treturn true + false;\n\tend\n\treturn 1;\nend\n",
                "NoMethodError: undefined method `+' for true:TrueClass"),
            new Case("foobar", "NameError: undefined local variable or method `foobar' for main:Object"),
            new Case("Foobar", "NameError: uninitialized constant Foobar"),
            new Case(
                "\n\t\t\tdef foo x, y\n\t\t\tend\n\n\t\t\tfoo 1\n\t\t\t",
                "ArgumentError: wrong number of arguments (given 1, expected 2)"),
        };

        for (Case tt : tests) {
            Environment env = ObjectPackage.newEnvironment();
            env.set("self", mainSelf());
            Evaluated r = testEval(tt.input(), env);

            if (r.err() == null) {
                fail("no error returned. got=" + (r.obj() == null ? "<nil>" : r.obj().getClass().getSimpleName()));
            }

            Throwable cause = errorsCause(r.err());
            // Go: `errors.Cause(err).(object.RubyObject)`; not ok => log and FailNow
            assertInstanceOf(
                RubyObject.class, cause, () -> "Error is not a RubyObject, got " + r.err().getClass().getSimpleName());
            RubyObject actual = (RubyObject) cause;

            testExceptionObject(actual, tt.expectedMessage());
        }
    }

    // go: evaluator.mustGet
    static RubyObject mustGet(Optional<RubyObject> obj) {
        if (obj.isEmpty()) {
            throw new IllegalStateException("object not found"); // Go panics
        }
        return obj.get();
    }

    // go: evaluator.TestExceptionHandlingBlock
    @org.junit.jupiter.api.Order(8)
    @TestFactory
    Stream<DynamicTest> TestExceptionHandlingBlock() {
        record Case(String input, Supplier<Throwable> err, Supplier<RubyObject> output) {}
        List<Case> tests = List.of(
            new Case("begin\n2\nend", null, () -> integer(2)),
            new Case("\nbegin\n\t2\nrescue Exception => e\n\t4\nend", null, () -> integer(2)),
            new Case(
                "\nbegin\n\traise Exception\nend",
                () -> ObjectPackage.newException("Exception"),
                null),
            new Case("\nbegin\n\traise Exception\nrescue Exception\n\t4\nend", null, () -> integer(4)),
            new Case(
                "\nbegin\n\traise Exception.new \"foo\"\nrescue Exception => e\n\te.to_s\nend",
                null,
                () -> str("foo")),
            new Case("\nbegin\n\traise StandardError.new \"foo\"\nrescue\n\t5\nend", null, () -> integer(5)),
            new Case(
                "\nbegin\n\traise StandardError.new \"bar\"\nrescue => e\n\te.to_s\nend",
                null,
                () -> str("bar")),
            new Case(
                "\nbegin\n\traise Exception.new \"qux\"\nrescue\n\t3\nend",
                () -> ObjectPackage.newException("qux"),
                null),
            new Case("\nbegin\n\traise StandardError.new \"qux\"\nrescue\n\t3\nend", null, () -> integer(3)));

        return tests.stream().map(tt -> {
            if (tt.err() == null) {
                return dynamicTest("catched exception", () -> {
                    Environment env = ObjectPackage.newMainEnvironment();
                    Evaluated r = testEval(tt.input(), env);
                    checkError(r.err());

                    RubyObject output = tt.output().get();
                    if (!deepEqual(r.obj(), output)) {
                        fail("Expected result to equal\n" + output + "\n\tgot\n" + r.obj());
                    }
                });
            }
            return dynamicTest("uncaught exception", () -> {
                Environment env = ObjectPackage.newMainEnvironment();
                Evaluated r = testEval(tt.input(), env);
                if (r.obj() != null) {
                    fail("expected result to be nil");
                }

                Throwable expected = tt.err().get();
                Throwable cause = errorsCause(r.err());
                if (!deepEqual(cause, expected)) {
                    fail("Expected err to equal\n" + expected + "\n\tgot\n" + cause);
                }
            });
        });
    }

    // go: evaluator.TestScopedIdentifierExpression
    @org.junit.jupiter.api.Order(9)
    @Test
    void TestScopedIdentifierExpression() {
        Optional<RubyObject> objectClassObject = ObjectPackage.newMainEnvironment().get("Object");
        RubyObject found = objectClassObject.orElse(null);
        RubyClassObject objectClass = assertInstanceOf(RubyClassObject.class, found);
        record Case(String input, String expectedInspect, RubyClass expectedClass) {}
        Case[] tests = {
            new Case(
                "\n\t\t\tmodule A\n\t\t\t\tmodule B\n\t\t\t\tend\n\t\t\tend\n\t\t\tA::B\n\t\t\t",
                ObjectPackage.newModule("B", null).inspect(),
                ObjectPackage.newModule("B", null).class_()),
            new Case(
                "\n\t\t\tmodule A\n\t\t\t\tclass B\n\t\t\t\tend\n\t\t\tend\n\t\t\tA::B\n\t\t\t",
                ObjectPackage.newClass("B", objectClass, null).inspect(),
                ObjectPackage.newClass("B", objectClass, null).class_()),
            new Case(
                "\n\t\t\tclass A\n\t\t\t\tclass B\n\t\t\t\tend\n\t\t\tend\n\t\t\tA::B\n\t\t\t",
                ObjectPackage.newClass("B", objectClass, null).inspect(),
                ObjectPackage.newClass("B", objectClass, null).class_()),
            new Case(
                "\n\t\t\tclass A\n\t\t\t\tmodule B\n\t\t\t\tend\n\t\t\tend\n\t\t\tA::B\n\t\t\t",
                ObjectPackage.newModule("B", null).inspect(),
                ObjectPackage.newModule("B", null).class_()),
            new Case(
                "\n\t\t\tmodule A\n\t\t\t\tmodule B\n\t\t\t\t\tmodule C\n\t\t\t\t\tend\n\t\t\t\tend\n\t\t\tend\n\t\t\tA::B::C\n\t\t\t",
                ObjectPackage.newModule("C", null).inspect(),
                ObjectPackage.newModule("C", null).class_()),
            new Case(
                "\n\t\t\tmodule A\n\t\t\t\tTen = 10\n\t\t\tend\n\t\t\tA::Ten\n\t\t\t",
                ObjectPackage.newInteger(10).inspect(),
                ObjectPackage.newInteger(10).class_()),
            new Case(
                "\n\t\t\tclass A\n\t\t\t\tdef bar\n\t\t\t\t\t13\n\t\t\t\tend\n\t\t\tend\n\t\t\tA.new::bar\n\t\t\t",
                ObjectPackage.newInteger(13).inspect(),
                ObjectPackage.newInteger(13).class_()),
        };

        for (Case tt : tests) {
            Environment env = ObjectPackage.newMainEnvironment();
            Evaluated r = testEval(tt.input(), env);
            checkError(r.err());

            String actual = r.obj().inspect();

            if (!tt.expectedInspect().equals(actual)) {
                fail("Expected eval return to equal\n" + tt.expectedInspect() + "\n\tgot\n" + actual);
            }

            if (!deepEqual(tt.expectedClass(), r.obj().class_())) {
                fail("Expected eval return class to equal\n" + tt.expectedClass() + "\n\tgot\n" + r.obj().class_());
            }
        }
    }

    // go: evaluator.TestInstanceVariable
    @org.junit.jupiter.api.Order(10)
    @Test
    void TestInstanceVariable() {
        record Case(String input, RubyObject output) {}
        Case[] tests = {
            new Case("\nclass X\n\t@foo\nend", ObjectPackage.NIL),
            new Case("@foo", ObjectPackage.NIL),
        };

        for (Case tt : tests) {
            Evaluated r = testEval(tt.input(), ObjectPackage.newMainEnvironment());
            checkError(r.err());

            if (r.obj() != tt.output()) { // Go compares pointers
                fail("Expected result to equal " + tt.output() + ", got " + r.obj());
            }
        }
    }

    // go: evaluator.TestAssignment
    @org.junit.jupiter.api.Order(11)
    @TestFactory
    Stream<DynamicTest> TestAssignment() {
        return Stream.of(
            dynamicTest("assign to hash", () -> {
                record Case(String name, String input, Object expected) {}
                Case[] tests = {
                    new Case("return value for anonymous hash", "{:foo => 3}[:foo] = 5", 5),
                    new Case("return value for hash variable", "x = {:foo => 3}; x[:foo] = 5", 5),
                    new Case(
                        "variable value after hash assignment",
                        "x = {:foo => 3}; x[:foo] = 5; x",
                        Map.of(":foo", "5")),
                };

                for (Case tt : tests) {
                    Evaluated r = testEval(tt.input());
                    checkError(r.err());

                    testObject(r.obj(), tt.expected());
                }
            }),
            dynamicTest("assign to local variable", () -> {
                record Case(String input, long expected) {}
                Case[] tests = {
                    new Case("foo = 5", 5),
                    new Case("foo = 5; x = foo; x = 3; x", 3),
                    new Case("a = 5; a;", 5),
                    new Case("a = 5 * 5; a;", 25),
                    new Case("a = 5; b = a; b;", 5),
                    new Case("a = 5; b = a; c = a + b + 5; c;", 15),
                };

                for (Case tt : tests) {
                    Evaluated r = testEval(tt.input(), ObjectPackage.newMainEnvironment());
                    checkError(r.err());

                    testIntegerObject(r.obj(), tt.expected());
                }
            }),
            dynamicTest("assign more than one value", () -> {
                record Case(String input, Object expected) {}
                Case[] tests = {
                    new Case("foo = 5, 4", List.of("5", "4")),
                    new Case("foo = 5, 4; foo", List.of("5", "4")),
                    new Case("@foo = 5, 6; @foo", List.of("5", "6")),
                };

                for (Case tt : tests) {
                    Evaluated r = testEval(tt.input(), ObjectPackage.newMainEnvironment());
                    checkError(r.err());

                    testObject(r.obj(), tt.expected());
                }
            }),
            dynamicTest("assign to InstanceVariable", () -> {
                record Case(String input, long expected) {}
                Case[] tests = {
                    new Case("@foo = 5", 5),
                    new Case("@foo = 5; x = @foo; x = 3; x", 3),
                };

                for (Case tt : tests) {
                    Evaluated r = testEval(tt.input(), ObjectPackage.newMainEnvironment());
                    checkError(r.err());

                    testIntegerObject(r.obj(), tt.expected());
                }
            }),
            dynamicTest("assign to array", () -> {
                record Case(String input, int size, List<RubyObject> elements) {}
                Case[] tests = {
                    new Case("x = [3]; x[0] = 5; x", 1, List.of(integer(5))),
                    new Case("x = []; x[0] = 5; x", 1, List.of(integer(5))),
                    new Case(
                        "x = [3]; x[3] = 5; x",
                        4,
                        Arrays.asList(integer(3), ObjectPackage.NIL, ObjectPackage.NIL, integer(5))),
                };

                for (Case tt : tests) {
                    Evaluated r = testEval(tt.input());
                    checkError(r.err());

                    Array array = assertInstanceOf(
                        Array.class, r.obj(), () -> "Expected to eval to array, got " + r.obj());

                    if (len(array.elements) != tt.size()) {
                        fail("Expected array size to equal " + tt.size() + ", got " + len(array.elements));
                    }

                    if (!deepEqual(array.elements, tt.elements())) {
                        fail("Expected elements to equal\n" + tt.elements() + "\n\tgot\n" + array.elements);
                    }
                }
            }),
            dynamicTest("assign operator on local variable", () -> {
                record Case(String input, long expected) {}
                Case[] tests = {
                    new Case("foo = 2; foo += 5", 7),
                    new Case("foo = 5; foo -= 3; foo", 2),
                };

                for (Case tt : tests) {
                    Evaluated r = testEval(tt.input(), ObjectPackage.newMainEnvironment());
                    checkError(r.err());

                    testIntegerObject(r.obj(), tt.expected());
                }
            }));
    }

    // go: evaluator.TestMultiAssignment
    @org.junit.jupiter.api.Order(12)
    @TestFactory
    Stream<DynamicTest> TestMultiAssignment() {
        record Case(String name, String input, Supplier<Array> output) {}
        List<Case> tests = List.of(
            new Case(
                "evenly distributed sides",
                "x, y, z = 1, 2, 3; [x, y, z]",
                () -> arrayOf(integer(1), integer(2), integer(3))),
            new Case(
                "value side one less",
                "x, y, z = 1, 2; [x, y, z]",
                () -> arrayOf(integer(1), integer(2), ObjectPackage.NIL)),
            new Case(
                "value side two less",
                "x, y, z = 1; [x, y, z]",
                () -> arrayOf(integer(1), ObjectPackage.NIL, ObjectPackage.NIL)),
            new Case(
                "lhs with array index and instance var",
                "x = []; x[0], y, @z = 1, 2, 3; [x[0], y, @z]",
                () -> arrayOf(integer(1), integer(2), integer(3))),
            new Case(
                "lhs with global and const",
                "$x, Y = 1, 2; [$x, Y]",
                () -> arrayOf(integer(1), integer(2))));

        return tests.stream().map(tt -> dynamicTest(tt.name(), () -> {
            Evaluated r = testEval(tt.input(), ObjectPackage.newMainEnvironment());
            checkError(r.err());

            Array output = tt.output().get();
            if (!deepEqual(output, r.obj())) {
                fail("Expected result to equal\n" + output.inspect() + "\n\tgot\n" + r.obj().inspect());
            }
        }));
    }

    // go: evaluator.TestGlobalAssignmentExpression
    @org.junit.jupiter.api.Order(13)
    @TestFactory
    Stream<DynamicNode> TestGlobalAssignmentExpression() {
        record Case(String input, long expected) {}
        List<Case> tests = List.of(
            new Case("$a = 5; $a;", 5),
            new Case("$a = 5 * 5; $a;", 25),
            new Case("$a = 5; $b = $a; $b;", 5),
            new Case("$a = 5; $b = $a; $c = $a + $b + 5; $c;", 15));

        return Stream.<DynamicNode>of(
            dynamicContainer(
                "assignments",
                tests.stream().map(tt -> dynamicTest(tt.input(), () -> {
                    Evaluated r = testEval(tt.input());
                    checkError(r.err());
                    testIntegerObject(r.obj(), tt.expected());
                }))),
            dynamicTest("set as global", () -> {
                String input = "$Foo = 3";

                Environment outer = ObjectPackage.newEnvironment();
                Environment env = ObjectPackage.newEnclosedEnvironment(outer);
                Evaluated r = testEval(input, env);
                checkError(r.err());

                Optional<RubyObject> got = outer.get("$Foo");
                if (got.isEmpty()) {
                    fail("Expected $FOO to be set in outer env, was not");
                }

                got = env.clone().get("$Foo");
                if (got.isPresent()) {
                    fail("Expected $FOO not to be set in inner env");
                }
            }));
    }

    // go: evaluator.TestModuleObject
    @org.junit.jupiter.api.Order(14)
    @TestFactory
    Stream<DynamicTest> TestModuleObject() {
        return Stream.of(
            dynamicTest("module definition", () -> {
                record Case(
                    String input,
                    String expectedName,
                    Map<String, String> expectedMethods,
                    RubyObject expectedReturn) {}
                Case[] tests = {
                    new Case(
                        "module Foo\n\t\t\t\tdef a\n\t\t\t\t\"foo\"\n\t\t\t\tend\n\t\t\t\tend",
                        "Foo",
                        Map.of("a", "fn() {\nfoo\n}"),
                        sym("a")),
                    new Case("module Foo\n\t\t\t\t3\n\t\t\t\tend", "Foo", Map.of(), integer(3)),
                    new Case("module Foo\n\t\t\t\tend", "Foo", Map.of(), ObjectPackage.NIL),
                };

                for (Case tt : tests) {
                    Environment env = mainSelfEnv();
                    Evaluated r = testEval(tt.input(), env);
                    checkError(r.err());

                    if (!deepEqual(r.obj(), tt.expectedReturn())) {
                        fail("Expected return object to equal\n" + tt.expectedReturn() + "\n\tgot\n" + r.obj());
                    }

                    Optional<RubyObject> module = env.get(tt.expectedName());
                    assertTrue(module.isPresent(), "Expected module to exist in env");

                    Map<String, String> actualMethods = functionMethods(module.get().class_());

                    if (!deepEqual(tt.expectedMethods(), actualMethods)) {
                        fail("Expected module methods to equal\n" + tt.expectedMethods() + "\n\tgot\n" + actualMethods);
                    }
                }
            }),
            dynamicTest("self after module definition", () -> {
                String input = "\n\t\tmodule Foo\n\t\t\tdef a\n\t\t\t\t\"foo\"\n\t\t\tend\n\t\tend\n\t\t";

                Self main = mainSelf();
                Environment env = ObjectPackage.newEnvironment();
                env.set("self", main);
                Evaluated r = testEval(input, env);
                checkError(r.err());

                Optional<RubyObject> self = env.get("self");
                assertTrue(self.isPresent(), "Expected self in the env");

                if (!deepEqual(main, self.get())) {
                    fail("Expected self to equal\n" + main + "\n\tgot\n" + self.get());
                }
            }),
            dynamicTest("module as open classes", () -> {
                String input = "module Foo\n\t\t\t\tdef a\n\t\t\t\t\t\"foo\"\n\t\t\t\tend\n\t\t\tend\n"
                    + "\t\t\tmodule Foo\n\t\t\t\tdef b\n\t\t\t\t\t\"bar\"\n\t\t\t\tend\n\t\t\tend\n\t\t\t";
                Environment env = mainSelfEnv();
                Evaluated r = testEval(input, env);
                checkError(r.err());

                Optional<RubyObject> module = env.get("Foo");
                assertTrue(module.isPresent(), "Expected module to exist in env");

                Map<String, String> actualMethods = functionMethods(module.get().class_());

                Map<String, String> expectedMethods = Map.of(
                    "a", "fn() {\nfoo\n}",
                    "b", "fn() {\nbar\n}");

                if (!deepEqual(expectedMethods, actualMethods)) {
                    fail("Expected module methods to equal\n" + expectedMethods + "\n\tgot\n" + actualMethods);
                }
            }));
    }

    // go: evaluator.TestClassObject
    @org.junit.jupiter.api.Order(15)
    @Test
    void TestClassObject() {
        record Case(
            String input,
            String expectedName,
            String expectedSuperclass,
            Map<String, String> expectedMethods,
            RubyObject expectedReturn) {}
        Case[] tests = {
            new Case(
                "class Foo\n\t\t\t\tdef a\n\t\t\t\t\t\"foo\"\n\t\t\t\tend\n\t\t\tend",
                "Foo",
                "Object",
                Map.of("a", "fn() {\nfoo\n}"),
                sym("a")),
            new Case("class Foo\n\t\t\t\t3\n\t\t\tend", "Foo", "Object", Map.of(), integer(3)),
            new Case("class Foo\n\t\t\tend", "Foo", "Object", Map.of(), ObjectPackage.NIL),
            new Case("class Foo < BasicObject\n\t\t\tend", "Foo", "BasicObject", Map.of(), ObjectPackage.NIL),
        };

        for (Case tt : tests) {
            Environment env = ObjectPackage.newMainEnvironment();
            Evaluated r = testEval(tt.input(), env);
            checkError(r.err());

            if (!deepEqual(r.obj(), tt.expectedReturn())) {
                fail("Expected return object to equal\n" + tt.expectedReturn() + "\n\tgot\n" + r.obj());
            }

            Optional<RubyObject> class_ = env.get(tt.expectedName());
            assertTrue(class_.isPresent(), "Expected class to exist in env");

            RubyClassObject classClass = assertInstanceOf(
                RubyClassObject.class,
                class_.get(),
                () -> "Expected class to be a object.RubyClassObject, got " + class_.get());

            RubyClassObject superClass = assertInstanceOf(RubyClassObject.class, classClass.superClass());

            if (!superClass.inspect().equals(tt.expectedSuperclass())) {
                fail("Expected superclass \"" + tt.expectedSuperclass() + "\", got \"" + superClass.inspect() + "\"");
            }

            Map<String, String> actualMethods = new HashMap<>();
            Map<String, RubyMethod> methods = classClass.methods().getAll();
            for (Map.Entry<String, RubyMethod> e : methods.entrySet()) {
                if (e.getValue() instanceof Function function) {
                    actualMethods.put(e.getKey(), function.string());
                }
            }

            if (!deepEqual(tt.expectedMethods(), actualMethods)) {
                fail("Expected class methods to equal\n" + tt.expectedMethods() + "\n\tgot\n" + actualMethods);
            }
        }
    }

    // go: evaluator.TestFunctionObject
    @org.junit.jupiter.api.Order(16)
    @TestFactory
    Stream<DynamicTest> TestFunctionObject() {
        record funcParam(String name, RubyObject defaultValue) {}
        return Stream.of(
            dynamicTest("methods without receiver", () -> {
                record Case(String input, List<funcParam> expectedParameters, String expectedBody) {}
                Case[] tests = {
                    new Case("def foo x; x + 2; end", List.of(new funcParam("x", null)), "(x + 2)"),
                    new Case("def foo\n\t\t\t\t2\n\t\t\t\tend", List.of(), "2"),
                    new Case("def foo; 2; end", List.of(), "2"),
                    new Case("def foo x = 4; 2; end", List.of(new funcParam("x", integer(4))), "2"),
                };

                for (Case tt : tests) {
                    Environment env = mainSelfEnv();
                    Evaluated r = testEval(tt.input(), env);
                    checkError(r.err());
                    Symbol sym = assertInstanceOf(
                        Symbol.class, r.obj(), () -> "object is not Symbol. got=" + r.obj());
                    if (!sym.value.equals("foo")) {
                        fail("Expected returned symbol to have value \"foo\", got \"" + sym.value + "\"");
                    }

                    RubyObject self = env.get("self").orElse(null);
                    Optional<RubyMethod> method = self.class_().methods().get("foo");
                    assertTrue(method.isPresent(), "Expected function to be added to self");
                    Function fn = assertInstanceOf(Function.class, method.get(), "self method is not Function");

                    if (len(fn.parameters) != tt.expectedParameters().size()) {
                        fail("function has wrong parameters. Parameters=" + fn.parameters);
                    }

                    for (int i = 0; i < fn.parameters.size(); i++) {
                        object.FunctionParameter param = fn.parameters.get(i);
                        funcParam testParam = tt.expectedParameters().get(i);
                        if (!testParam.name().equals(param.name)) {
                            fail("Expected parameter " + (i + 1) + " to have name \"" + testParam.name()
                                + "\", got \"" + param.name + "\"");
                        }
                        if (!deepEqual(testParam.defaultValue(), param.default_)) {
                            fail("Expected parameter " + (i + 1) + " to have default " + testParam.defaultValue()
                                + ", got " + param.default_);
                        }
                    }

                    if (!fn.body.string().equals(tt.expectedBody())) {
                        fail("body is not \"" + tt.expectedBody() + "\". got=\"" + fn.body.string() + "\"");
                    }
                }
            }),
            dynamicTest("methods with variable receiver", () -> {
                Environment env = mainSelfEnv();
                String input = "a = \"foo\"\ndef a.truth\n\t42\nend\n";

                Evaluated r = testEval(input, env);
                checkError(r.err());

                Optional<RubyObject> a = env.get("a");
                assertTrue(a.isPresent(), "Expected env to have 'a'");

                Optional<RubyMethod> method = a.get().class_().methods().get("truth");
                assertTrue(method.isPresent(), "Expected function to be added to 'a'");
                assertInstanceOf(Function.class, method.get(), "method is not Function");
            }),
            dynamicTest("methods with const receiver", () -> {
                Environment env = ObjectPackage.newMainEnvironment();
                env.set("self", mainSelf());
                String input = "class A\nend\n\ndef A.truth\n\t42\nend\n";

                Evaluated r = testEval(input, env);
                checkError(r.err());

                Optional<RubyObject> A = env.get("A");
                assertTrue(A.isPresent(), "Expected env to have 'A'");

                Optional<RubyMethod> method = A.get().class_().methods().get("truth");
                assertTrue(method.isPresent(), "Expected function to be added to 'A'");
                assertInstanceOf(Function.class, method.get(), "method is not Function");
            }),
            dynamicTest("methods with self in main", () -> {
                Environment env = mainSelfEnv();
                String input = "\ndef self.truth\n\t42\nend\n";

                Evaluated r = testEval(input, env);
                checkError(r.err());

                RubyObject self = env.get("self").orElse(null);

                Optional<RubyMethod> method = self.class_().methods().get("truth");
                assertTrue(method.isPresent(), "Expected function to be added to 'main'");
                assertInstanceOf(Function.class, method.get(), "method is not Function");
            }),
            dynamicTest("methods with self in class", () -> {
                Environment env = ObjectPackage.newMainEnvironment();
                String input = "\nclass A\n\tdef self.truth\n\t\t42\n\tend\nend\n";

                Evaluated r = testEval(input, env);
                checkError(r.err());

                Optional<RubyObject> A = env.get("A");
                assertTrue(A.isPresent(), "Expected env to have 'A'");

                Optional<RubyMethod> method = A.get().class_().methods().get("truth");
                assertTrue(method.isPresent(), "Expected function to be added to 'A'");
                assertInstanceOf(Function.class, method.get(), "method is not Function");
            }));
    }

    // go: evaluator.TestFunctionApplication
    @org.junit.jupiter.api.Order(17)
    @Test
    void TestFunctionApplication() {
        record Case(String input, long expected) {}
        Case[] tests = {
            new Case("def identity x; x; end; identity(5);", 5),
            new Case("def identity x; return x; end; identity(5);", 5),
            new Case("def double x; x * 2; end; double(5);", 10),
            new Case("def add x, y; x + y; end; add(5, 5);", 10),
            new Case("def add x, y; x + y; end; add(5 + 5, add(5, 5));", 20),
            new Case("def double x; x * 2; end; double 5;", 10),
            new Case("def identity x; x; end; identity 5;", 5),
            new Case("def foo; 3; end; foo;", 3),
        };

        for (Case tt : tests) {
            Environment env = mainSelfEnv();
            Evaluated r = testEval(tt.input(), env);
            checkError(r.err());
            testIntegerObject(r.obj(), tt.expected());
        }
    }

    // go: evaluator.TestGlobalLiteral
    @org.junit.jupiter.api.Order(18)
    @Test
    void TestGlobalLiteral() {
        String input = "$foo = 'bar'; $foo";

        Evaluated r = testEval(input);
        checkError(r.err());
        String_ str = assertInstanceOf(String_.class, r.obj(), () -> "object is not String. got=" + r.obj());

        assertEquals("bar", str.value, "String has wrong value");
    }

    // go: evaluator.TestStringLiteral
    @org.junit.jupiter.api.Order(19)
    @Test
    void TestStringLiteral() {
        String input = "\"Hello World!\"";

        Evaluated r = testEval(input);
        checkError(r.err());
        String_ str = assertInstanceOf(String_.class, r.obj(), () -> "object is not String. got=" + r.obj());

        assertEquals("Hello World!", str.value, "String has wrong value");
    }

    // go: evaluator.TestStringConcatenation
    @org.junit.jupiter.api.Order(20)
    @Test
    void TestStringConcatenation() {
        String input = "\"Hello\" + \" \" + \"World!\"";

        Evaluated r = testEval(input);
        checkError(r.err());
        String_ str = assertInstanceOf(String_.class, r.obj(), () -> "object is not String. got=" + r.obj());

        assertEquals("Hello World!", str.value, "String has wrong value");
    }

    // go: evaluator.TestSymbolLiteral
    @org.junit.jupiter.api.Order(21)
    @Test
    void TestSymbolLiteral() {
        String input = ":foobar;";

        Evaluated r = testEval(input);
        checkError(r.err());
        Symbol sym = assertInstanceOf(Symbol.class, r.obj(), () -> "object is not Symbol. got=" + r.obj());

        assertEquals("foobar", sym.value, "Symbol has wrong value");
    }

    // go: evaluator.TestMethodCalls
    @org.junit.jupiter.api.Order(22)
    @Test
    void TestMethodCalls() {
        String input = "x = 2; x.foo :bar";

        Evaluated r = testEval(input);

        if (r.err() == null) {
            fail("Expected error, got " + r.obj());
        }
    }

    // go: evaluator.TestArrayLiterals
    @org.junit.jupiter.api.Order(23)
    @Test
    void TestArrayLiterals() {
        String input = "[1, 2 * 2, 3 + 3]";
        Evaluated r = testEval(input);
        checkError(r.err());

        Array result = assertInstanceOf(Array.class, r.obj(), () -> "object is not Array. got=" + r.obj());
        assertEquals(3, len(result.elements), "array has wrong num of elements");
        testIntegerObject(result.elements.get(0), 1);
        testIntegerObject(result.elements.get(1), 4);
        testIntegerObject(result.elements.get(2), 6);
    }

    // go: evaluator.TestArrayIndexExpressions
    @org.junit.jupiter.api.Order(24)
    @Test
    void TestArrayIndexExpressions() {
        record Case(String input, Object expected) {}
        Case[] tests = {
            new Case("[1, 2, 3][0]", 1),
            new Case("[1, 2, 3][1]", 2),
            new Case("[1, 2, 3][2]", 3),
            new Case("i = 0; [1][i];", 1),
            new Case("[1, 2, 3][1 + 1];", 3),
            new Case("myArray = [1, 2, 3]; myArray[2];", 3),
            new Case("myArray = [1, 2, 3]; myArray[0] + myArray[1] + myArray[2];", 6),
            new Case("myArray = [1, 2, 3]; i = myArray[0]; myArray[i]", 2),
            new Case("[1, 2, 3][3]", null),
            new Case("[1, 2, 3][-1]", 3),
            new Case("[1, 2, 3][-2]", 2),
            new Case("[1, 2, 3][-3]", 1),
            new Case("[1, 2, 3][-4]", null),
        };

        for (Case tt : tests) {
            Evaluated r = testEval(tt.input());
            checkError(r.err());
            if (tt.expected() instanceof Integer integer) {
                testIntegerObject(r.obj(), integer.longValue());
            } else {
                testNilObject(r.obj());
            }
        }
    }

    // go: evaluator.TestNilExpression
    @org.junit.jupiter.api.Order(25)
    @Test
    void TestNilExpression() {
        String input = "nil";
        Evaluated r = testEval(input);
        checkError(r.err());
        testNilObject(r.obj());
    }

    // go: evaluator.TestSelfExpression
    @org.junit.jupiter.api.Order(26)
    @Test
    void TestSelfExpression() {
        String input = "self";

        Environment env = ObjectPackage.newMainEnvironment();
        env.set("self", selfOf(integer(3), "3"));
        Evaluated r = testEval(input, env);
        checkError(r.err());

        Self self = assertInstanceOf(
            Self.class, r.obj(), () -> "Expected evaluated object to be object.Self, got=" + r.obj());

        testIntegerObject(self.rubyObject, 3);
    }

    // go: evaluator.TestHashLiteral
    @org.junit.jupiter.api.Order(27)
    @Test
    void TestHashLiteral() {
        String input = "{\"foo\" => 42, :bar => 2, true => false, nil => true, 2 => 2}";

        Environment env = ObjectPackage.newMainEnvironment();
        Evaluated r = testEval(input, env);
        checkError(r.err());

        Hash hash = assertInstanceOf(
            Hash.class, r.obj(), () -> "Expected evaluated object to be *object.Hash, got=" + r.obj());

        Map<String, RubyObject> expected = new HashMap<>();
        expected.put("foo", integer(42));
        expected.put(":bar", integer(2));
        expected.put("true", ObjectPackage.FALSE);
        expected.put("nil", ObjectPackage.TRUE);
        expected.put("2", integer(2));

        Map<String, RubyObject> actual = new HashMap<>();
        for (Map.Entry<RubyObject, RubyObject> e : hash.map().entrySet()) {
            actual.put(e.getKey().inspect(), e.getValue());
        }

        if (!deepEqual(expected, actual)) {
            fail("Expected hash to equal\n" + expected + "\n\tgot\n" + actual);
        }
    }

    // go: evaluator.TestHashIndexExpressions
    @org.junit.jupiter.api.Order(28)
    @Test
    void TestHashIndexExpressions() {
        record Case(String input, Object expected) {}
        Case[] tests = {
            new Case("{'foo' => 1, 'bar' => 2, 'qux' => 3}['foo']", 1),
            new Case("{'foo' => 1, 'bar' => 2, 'qux' => 3}['bar']", 2),
            new Case("{'foo' => 1, 'bar' => 2, 'qux' => 3}['qux']", 3),
            new Case("i = 'foo'; {'foo'=>1}[i];", 1),
            new Case("{1=>1, 2=>2, 3=>3}[1 + 1];", 2),
            new Case("myHash = {1=>1, 2=>2, 3=>3}; myHash[2];", 2),
            new Case("myHash = {0=>1, 1=>2, 2=>3}; myHash[0] + myHash[1] + myHash[2];", 6),
            new Case("myHash = {0=>1, 1=>2, 2=>3}; i = myHash[0]; myHash[i]", 2),
            new Case("{0=>1, 1=>2, 2=>3}[3]", null),
            new Case("{0=>1, 1=>2, 2=>3}[-1]", null),
            new Case("{:foo => 1, :bar => 2, :qux => 3}[:qux]", 3),
            new Case("{'foo' =>1, true => 2, false => 3}[true]", 2),
            new Case("{nil =>1, :qux => 2, 3=>3}[nil]", 1),
        };

        for (Case tt : tests) {
            Evaluated r = testEval(tt.input());
            checkError(r.err());
            if (tt.expected() instanceof Integer integer) {
                testIntegerObject(r.obj(), integer.longValue());
            } else {
                testNilObject(r.obj());
            }
        }
    }

    // go: evaluator.TestKeyword__File__
    @org.junit.jupiter.api.Order(29)
    @Test
    void TestKeyword__File__() {
        String input = "__FILE__";

        Environment env = ObjectPackage.newEnvironment();
        // (T, error) results are called directly: a thrown error fails the test like Go's checkError.
        ast.Program program = ParserPackage.parseFile(new go.token.FileSet(), "some_file.rb", input, 0);
        RubyObject evaluated = EvaluatorPackage.eval(program, env);

        String_ str = assertInstanceOf(
            String_.class, evaluated, () -> "Expected evaluated to be *object.String, got " + evaluated);

        String expected = "some_file.rb";

        assertEquals(expected, str.value, "Expected __FILE__ to equal");
    }

    // ======== Go helpers ========

    // go: evaluator.testExceptionObject
    static void testExceptionObject(RubyObject obj, String errorMessage) {
        if (!EvaluatorPackage.isError(obj)) {
            fail("Expected error or exception, got " + (obj == null ? "<nil>" : obj.getClass().getSimpleName()));
        }

        String actual = obj.inspect();

        if (!errorMessage.equals(actual)) {
            fail("Expected obj to stringify to \"" + errorMessage + "\", got \"" + actual + "\"");
        }
    }

    // go: evaluator.testNilObject
    static boolean testNilObject(RubyObject obj) {
        if (obj != ObjectPackage.NIL) { // Go compares pointers
            fail("object is not NIL. got=" + (obj == null ? "<nil>" : obj.getClass().getSimpleName() + " (" + obj + ")"));
            return false;
        }
        return true;
    }

    // go: evaluator.testEval
    static Evaluated testEval(String input, Environment... context) {
        Environment env = ObjectPackage.newEnvironment();
        if (context.length > 0) {
            env = context[0];
        }
        ast.Program program;
        try {
            program = ParserPackage.parseFile(new go.token.FileSet(), "", input, ParserPackage.PARSE_COMMENTS);
        } catch (RuntimeException err) { // only the translated Go errors, never the TODO Errors
            return new Evaluated(null, ObjectPackage.newSyntaxError(err));
        }
        try {
            return new Evaluated(EvaluatorPackage.eval(program, env), null);
        } catch (RuntimeException err) {
            return new Evaluated(null, err);
        }
    }

    // go: evaluator.checkError
    static void checkError(Throwable err) {
        if (err != null) {
            fail("Expected no error, got " + err.getClass().getSimpleName() + ":" + err);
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
        fail("type of object not handled. got=" + (exp == null ? "<nil>" : exp.getClass().getSimpleName()));
        return false;
    }

    // go: evaluator.testBooleanObject
    static boolean testBooleanObject(RubyObject obj, boolean expected) {
        Boolean_ result = assertInstanceOf(Boolean_.class, obj, () -> "object is not Boolean. got=" + obj);
        assertEquals(expected, result.value, "object has wrong value");
        return true;
    }

    // go: evaluator.testIntegerObject
    static boolean testIntegerObject(RubyObject obj, long expected) {
        Integer_ result = assertInstanceOf(Integer_.class, obj, () -> "object is not Integer. got=" + obj);
        assertEquals(expected, result.value, "object has wrong value");
        return true;
    }

    // go: evaluator.testSymbolObject
    static boolean testSymbolObject(RubyObject obj, String expected) {
        Symbol result = assertInstanceOf(Symbol.class, obj, () -> "object is not Symbol. got=" + obj);
        assertEquals(expected, result.value, "object has wrong value");
        return true;
    }

    // go: evaluator.testStringObject
    static boolean testStringObject(RubyObject obj, String expected) {
        String_ result = assertInstanceOf(String_.class, obj, () -> "object is not String. got=" + obj);
        assertEquals(expected, result.value, "object has wrong value");
        return true;
    }

    // go: evaluator.testHashObject
    static boolean testHashObject(RubyObject obj, Map<String, String> expected) {
        Hash result = assertInstanceOf(Hash.class, obj, () -> "object is not Hash. got=" + obj);
        Map<String, String> hashMap = new HashMap<>();
        for (Map.Entry<RubyObject, RubyObject> e : result.map().entrySet()) {
            hashMap.put(e.getKey().inspect(), e.getValue().inspect());
        }
        assertEquals(expected, hashMap, "object has wrong value");
        return true;
    }

    // go: evaluator.testArrayObject
    static boolean testArrayObject(RubyObject obj, List<String> expected) {
        Array result = assertInstanceOf(Array.class, obj, () -> "object is not Array. got=" + obj);
        List<String> array = new ArrayList<>();
        for (RubyObject v : result.elements == null ? List.<RubyObject>of() : result.elements) {
            array.add(v.inspect());
        }
        assertEquals(expected, array, "object has wrong value");
        return true;
    }
}
