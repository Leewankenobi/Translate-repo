package interpreter;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import object.Array;
import object.Integer_;
import object.Module_;
import object.NameError;
import object.ObjectPackage;
import object.RubyClassObject;
import object.RubyObject;
import object.Self;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class InterpreterTest {
    /** Go {@code (RubyObject, error)} result: {@code err == null} is Go {@code err == nil}. */
    record Result(RubyObject result, RuntimeException err) {}

    /** Catches only RuntimeException (translated Go errors), never Error (TODO stubs). */
    static Result call(Supplier<RubyObject> f) {
        try {
            return new Result(f.get(), null);
        } catch (RuntimeException e) {
            return new Result(null, e);
        }
    }

    /** Go {@code errors.Cause}: innermost error of the cause chain (null stays null). */
    static Throwable errorsCause(Throwable err) {
        while (err != null) {
            Throwable next = err.getCause();
            if (next == null || next == err) break;
            err = next;
        }
        return err;
    }

    /** Go {@code err.Error()}. */
    static String errorString(Throwable t) {
        if (t instanceof NameError ne) return ne.error();
        return t.getMessage();
    }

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

    static void assertDeepEqual(Object expected, Object actual) {
        if (!deepEqual(expected, actual)) {
            fail("Expected\n" + expected + "\n\tgot\n" + actual);
        }
    }

    /** Interprets input; an error fails the test (Go: Expected no error). */
    static RubyObject interpretOk(String input) {
        Interpreter i = InterpreterPackage.new_();
        Result r = call(() -> i.interpret("", input));
        if (r.err() != null) {
            fail("Expected no error, got " + r.err().getClass().getSimpleName() + ":" + r.err());
        }
        return r.result();
    }

    // go: interpreter.TestInterpreterInterpret
    @org.junit.jupiter.api.Order(1)
    @TestFactory
    Stream<DynamicTest> TestInterpreterInterpret() {
        return Stream.of(dynamicTest("return proper result", () -> {
            String input = String.join("\n",
                "",
                "\t\t\tdef foo",
                "\t\t\t\t3",
                "\t\t\tend",
                "",
                "\t\t\tx = 5",
                "",
                "\t\t\tdef add x, y",
                "\t\t\t\tx + y",
                "\t\t\tend",
                "",
                "\t\t\tadd foo, x",
                "\t\t\t");
            Interpreter i = InterpreterPackage.new_();

            // Go panics on error: let the exception fail the test
            RubyObject out = i.interpret("", input);

            Integer_ res = assertInstanceOf(Integer_.class, out, "Expected *object.Integer");
            assertEquals(8L, res.value, "Expected result to equal 8");
        }));
    }

    // go: interpreter.TestModuleInEnv
    @org.junit.jupiter.api.Order(2)
    @Test
    void TestModuleInEnv() {
        String input = String.join("\n",
                "",
                "\t\tmodule Foo",
                "\t\t\tdef foo",
                "\t\t\t\t3",
                "\t\t\tend",
                "\t\tend",
                "\t\tFoo",
                "\t");
        RubyObject evaluated = interpretOk(input);
        assertInstanceOf(Module_.class, evaluated, "Expected evaluated return to be a object.Module");
    }

    // go: interpreter.TestInterpretModules
    @org.junit.jupiter.api.Order(3)
    @TestFactory
    Stream<DynamicTest> TestInterpretModules() {
        return Stream.of(
            dynamicTest("evaluate module object", () -> {
                String input = String.join("\n",
                "",
                "\t\tmodule Foo",
                "\t\t\tdef foo",
                "\t\t\t\t3",
                "\t\t\tend",
                "\t\tend",
                "\t\tFoo",
                "\t\t");
                RubyObject evaluated = interpretOk(input);
                Module_ module = assertInstanceOf(Module_.class, evaluated, "Expected module object");
                assertTrue(module.class_().methods().get("foo").isPresent(), "Expected class object to have method foo");
            }),
            dynamicTest("self after module definition", () -> {
                String input = String.join("\n",
                "",
                "\t\tmodule Foo",
                "\t\t\tdef foo",
                "\t\t\t\t3",
                "\t\t\tend",
                "\t\tend",
                "\t\tself",
                "\t\t");
                RubyObject evaluated = interpretOk(input);
                Self self = assertInstanceOf(Self.class, evaluated, "Expected self");
                assertEquals("main", self.name, "Expected main object");
            }),
            dynamicTest("module definitions do not overwrite but add", () -> {
                String input = String.join("\n",
                "",
                "\t\tmodule Foo",
                "\t\t\tdef foo",
                "\t\t\t\t3",
                "\t\t\tend",
                "\t\tend",
                "",
                "\t\tmodule Foo",
                "\t\t\tdef bar",
                "\t\t\t\t\"bar\"",
                "\t\t\tend",
                "\t\tend",
                "",
                "\t\tFoo",
                "\t\t");
                RubyObject evaluated = interpretOk(input);
                Module_ module = assertInstanceOf(Module_.class, evaluated, "Expected module object");
                assertTrue(module.class_().methods().get("foo").isPresent(), "Expected module object to have method foo");
                assertTrue(module.class_().methods().get("bar").isPresent(), "Expected module object to have method bar");
            }),
            dynamicTest("nested module definitions", () -> {
                String input = String.join("\n",
                "",
                "\t\tmodule Foo",
                "\t\t\tdef foo",
                "\t\t\t\t3",
                "\t\t\tend",
                "",
                "\t\t\tmodule Bar",
                "\t\t\t\tdef bar",
                "\t\t\t\t\t\"bar\"",
                "\t\t\t\tend",
                "\t\t\tend",
                "\t\t\tBar",
                "\t\tend",
                "\t\t");
                RubyObject evaluated = interpretOk(input);
                Module_ module = assertInstanceOf(Module_.class, evaluated, "Expected module object");
                assertEquals("Bar", module.inspect(), "Expected module object to stringify to 'Bar'");
                assertTrue(module.class_().methods().get("bar").isPresent(), "Expected module object to have method bar");
            }),
            dynamicTest("nested module definitions are scoped to the inner module", () -> {
                String input = String.join("\n",
                "",
                "\t\tmodule Foo",
                "\t\t\tmodule Bar",
                "\t\t\tend",
                "\t\tend",
                "\t\tBar",
                "\t\t");
                Interpreter i = InterpreterPackage.new_();
                Result r = call(() -> i.interpret("", input));
                assertNotNull(r.err(), "Expected error, got nil");
                NameError expected = ObjectPackage.newUninitializedConstantNameError("Bar");
                assertEquals(errorString(expected), errorString(errorsCause(r.err())),
                    "Expected error to equal " + errorString(expected));
            }));
    }

    // go: interpreter.TestInterpretClasses
    @org.junit.jupiter.api.Order(4)
    @TestFactory
    Stream<DynamicTest> TestInterpretClasses() {
        return Stream.of(
            dynamicTest("evaluate class object", () -> {
                String input = String.join("\n",
                "",
                "\t\tclass Foo",
                "\t\t\tdef foo",
                "\t\t\t\t3",
                "\t\t\tend",
                "\t\tend",
                "\t\tFoo",
                "\t\t");
                RubyObject evaluated = interpretOk(input);
                RubyClassObject classObject = assertInstanceOf(RubyClassObject.class, evaluated, "Expected class object");
                assertTrue(classObject.methods().get("foo").isPresent(), "Expected class object to have method foo");
            }),
            dynamicTest("self after class definition", () -> {
                String input = String.join("\n",
                "",
                "\t\tclass Foo",
                "\t\t\tdef foo",
                "\t\t\t\t3",
                "\t\t\tend",
                "\t\tend",
                "\t\tself",
                "\t\t");
                RubyObject evaluated = interpretOk(input);
                Self self = assertInstanceOf(Self.class, evaluated, "Expected self");
                assertEquals("main", self.name, "Expected main object");
            }),
            dynamicTest("class definitions do not overwrite but add", () -> {
                String input = String.join("\n",
                "",
                "\t\tclass Foo",
                "\t\t\tdef foo",
                "\t\t\t\t3",
                "\t\t\tend",
                "\t\tend",
                "",
                "\t\tclass Foo",
                "\t\t\tdef bar",
                "\t\t\t\t\"bar\"",
                "\t\t\tend",
                "\t\tend",
                "",
                "\t\tFoo",
                "\t\t");
                RubyObject evaluated = interpretOk(input);
                RubyClassObject classObject = assertInstanceOf(RubyClassObject.class, evaluated, "Expected class object");
                assertTrue(classObject.methods().get("foo").isPresent(), "Expected class object to have method foo");
                assertTrue(classObject.methods().get("bar").isPresent(), "Expected class object to have method bar");
            }),
            dynamicTest("nested class definitions", () -> {
                String input = String.join("\n",
                "",
                "\t\tclass Foo",
                "\t\t\tdef foo",
                "\t\t\t\t3",
                "\t\t\tend",
                "",
                "\t\t\tclass Bar",
                "\t\t\t\tdef bar",
                "\t\t\t\t\t\"bar\"",
                "\t\t\t\tend",
                "\t\t\tend",
                "\t\t\tBar",
                "\t\tend",
                "\t\t");
                RubyObject evaluated = interpretOk(input);
                RubyClassObject classObject = assertInstanceOf(RubyClassObject.class, evaluated, "Expected class object");
                assertEquals("Bar", classObject.inspect(), "Expected class object to stringify to 'Bar'");
                assertTrue(classObject.methods().get("bar").isPresent(), "Expected class object to have method bar");
            }),
            dynamicTest("nested class definitions are scoped to the inner class", () -> {
                String input = String.join("\n",
                "",
                "\t\tclass Foo",
                "\t\t\tclass Bar",
                "\t\t\tend",
                "\t\tend",
                "\t\tBar",
                "\t\t");
                Interpreter i = InterpreterPackage.new_();
                Result r = call(() -> i.interpret("", input));
                assertNotNull(r.err(), "Expected error, got nil");
                NameError expected = ObjectPackage.newUninitializedConstantNameError("Bar");
                assertEquals(errorString(expected), errorString(errorsCause(r.err())),
                    "Expected error to equal " + errorString(expected));
            }));
    }

    /** Creates the Go TestLoadPath temp dir with example.rb; returns its absolute file path. */
    private static Path loadPathFile(Path dir) throws IOException {
        Path abs = dir.resolve("example.rb");
        Files.write(abs, "$foo = 12".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return abs;
    }

    private static void removeAll(Path dir) throws IOException {
        try (Stream<Path> s = Files.walk(dir)) {
            s.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        }
    }

    // go: interpreter.TestLoadPath
    @org.junit.jupiter.api.Order(5)
    @TestFactory
    Stream<DynamicTest> TestLoadPath() {
        // Each case creates (and removes) its own temp dir: dynamic tests run after this method returns.
        return Stream.of(
            dynamicTest("load absolute file", () -> {
                Path dir = Files.createTempDirectory("example");
                try {
                    String abs = loadPathFile(dir).toString();
                    String input = "\n\t\trequire '" + abs + "'\n\t\t$foo\n\t\t";
                    Interpreter i = InterpreterPackage.new_();
                    Result r = call(() -> i.interpret("", input));
                    assertNull(r.err(), () -> "Expected no error, got " + r.err());
                } finally {
                    removeAll(dir);
                }
            }),
            dynamicTest("load outside the load path", () -> {
                Path dir = Files.createTempDirectory("example");
                try {
                    String base = loadPathFile(dir).getFileName().toString();
                    String input = "\n\t\trequire '" + base + "'\n\t\t$foo\n\t\t";
                    Interpreter i = InterpreterPackage.new_();
                    Result r = call(() -> i.interpret("", input));
                    Object expectedError = ObjectPackage.newNoSuchFileLoadError(base);
                    assertDeepEqual(expectedError, errorsCause(r.err()));
                } finally {
                    removeAll(dir);
                }
            }),
            dynamicTest("load within the load path", () -> {
                Path dir = Files.createTempDirectory("example");
                try {
                    Path abs = loadPathFile(dir);
                    String input = "\n\t\t$:.push '" + abs + "'\n\n\t\trequire '" + abs.getFileName() + "'\n\t\t$foo\n\t\t";
                    Interpreter i = InterpreterPackage.new_();
                    Result r = call(() -> i.interpret("", input));
                    assertNull(r.err(), () -> "Expected no error, got " + r.err());
                } finally {
                    removeAll(dir);
                }
            }));
    }

    // go: interpreter.TestMainMethodCalls
    @org.junit.jupiter.api.Order(6)
    @TestFactory
    Stream<DynamicTest> TestMainMethodCalls() {
        record Case(String name, String input, long expected) {}
        Case[] tests = {
            new Case("method with arguments",
                String.join("\n",
                "",
                "\t\tdef add x, y",
                "\t\t\tx + y",
                "\t\tend",
                "",
                "\t\tadd 7, 3",
                "\t\t"), 10),
            new Case("method with arguments and block",
                String.join("\n",
                "",
                "\t\tdef add x, y",
                "\t\t\tyield x + y",
                "\t\tend",
                "",
                "\t\tadd 7, 3 { |sum| sum - 5 }",
                "\t\t"), 5),
            new Case("method with arguments and block and __BLOCK__ as local variable",
                String.join("\n",
                "",
                "\t\tdef add x, y",
                "\t\t\t__BLOCK__ = 3",
                "\t\t\tyield x + y",
                "\t\tend",
                "",
                "\t\tadd 7, 3 { |sum| sum - 5 }",
                "\t\t"), 5),
        };
        return Stream.of(tests).map(tt -> dynamicTest(tt.name(), () -> {
            RubyObject evaluated = interpretOk(tt.input());
            Integer_ integer = assertInstanceOf(Integer_.class, evaluated, "Expected evaluated value to be *object.Integer");
            assertEquals(tt.expected(), integer.value, "Expected result to equal " + tt.expected());
        }));
    }

    // go: interpreter.TestMethodBlockLeakage
    @org.junit.jupiter.api.Order(7)
    @TestFactory
    Stream<DynamicTest> TestMethodBlockLeakage() {
        return Stream.of(
            dynamicTest("main methods", () -> {
                String input = String.join("\n",
                "",
                "\t\tdef add x, y",
                "\t\tyield x + y",
                "\t\tend",
                "",
                "\t\tdef sub x, y",
                "\t\tyield x - y",
                "\t\tend",
                "",
                "\t\tadd 7, 3 { |sum| sum - 5 }",
                "",
                "\t\tsub 10, 4",
                "\t\t");
                Interpreter i = InterpreterPackage.new_();
                Result r = call(() -> i.interpret("", input));
                Object expected = ObjectPackage.newNoBlockGivenLocalJumpError();
                assertDeepEqual(expected, errorsCause(r.err()));
            }),
            dynamicTest("custom class methods", () -> {
                String input = String.join("\n",
                "",
                "\t\tclass Foo",
                "\t\t\tdef add x, y",
                "\t\t\tyield x + y",
                "\t\t\tend",
                "",
                "\t\t\tdef sub x, y",
                "\t\t\tyield x - y",
                "\t\t\tend",
                "\t\tend",
                "",
                "\t\tfoo = Foo.new",
                "",
                "\t\tfoo.add 7, 3 { |sum| sum - 5 }",
                "",
                "\t\tfoo.sub 10, 4",
                "\t\t");
                Interpreter i = InterpreterPackage.new_();
                Result r = call(() -> i.interpret("", input));
                Object expected = ObjectPackage.newNoBlockGivenLocalJumpError();
                assertDeepEqual(expected, errorsCause(r.err()));
            }));
    }

    // go: interpreter.TestKernelTap
    @org.junit.jupiter.api.Order(8)
    @Test
    void TestKernelTap() {
        String input = String.join("\n",
                "",
                "\t\tx = []",
                "\t\tx.tap {|z|z.push(true)}",
                "\t");
        RubyObject evaluated = interpretOk(input);

        Array expected = new Array();
        expected.elements = new java.util.ArrayList<>(List.of(ObjectPackage.TRUE));
        assertDeepEqual(expected, evaluated);
    }
}
