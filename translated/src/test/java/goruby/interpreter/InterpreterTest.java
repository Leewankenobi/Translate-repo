package goruby.interpreter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import goruby.object.Array;
import goruby.object.Integer_;
import goruby.object.Module_;
import goruby.object.Objects;
import goruby.object.RubyClassObject;
import goruby.object.RubyObject;
import goruby.object.Self;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.lang.reflect.Field;
import java.lang.reflect.RecordComponent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import java.util.stream.Stream;

class InterpreterTest {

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
     * Interprets input; only Ruby errors (RuntimeExceptions that are RubyObjects) and plain Go errors
     * (IllegalStateException) are returned as the error; everything else (TODO stub error) propagates.
     */
    static Result<RubyObject> interpret(Interpreter i, String input) throws IOException {
        try {
            return new Result<>(i.interpret("", input), null);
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

    /** Interprets and fails when Go's `err != nil` check would fail (t.Fail). */
    static RubyObject mustInterpret(Interpreter i, String input) throws IOException {
        Result<RubyObject> r = interpret(i, input);
        if (r.err() != null) {
            fail("Expected no error, got " + typeName(r.err()) + ":" + r.err().getMessage());
        }
        return r.value();
    }

    // go: interpreter.TestInterpreterInterpret
    @org.junit.jupiter.api.Order(1)
    @Test
    void testInterpreterInterpret() throws Exception {
        sub("return proper result", () -> {
            String input = "\n\t\t\tdef foo\n\t\t\t\t3\n\t\t\tend\n\n\t\t\tx = 5\n\n\t\t\tdef add x, y\n\t\t\t\tx + y\n\t\t\tend\n\n\t\t\tadd foo, x\n\t\t\t";
            Interpreter i = Interpreters.new_();

            // Go panics on error: the exception propagates
            RubyObject out = i.interpret("", input);

            Integer_ res = assertInstanceOf(Integer_.class, out, "Expected *object.Integer, got " + typeName(out));
            assertEquals(8L, res.value, "Expected result to equal 8");
        });
    }

    // go: interpreter.TestModuleInEnv
    @org.junit.jupiter.api.Order(2)
    @Test
    void testModuleInEnv() throws Exception {
        String input = "\n\t\tmodule Foo\n\t\t\tdef foo\n\t\t\t\t3\n\t\t\tend\n\t\tend\n\t\tFoo\n\t";
        Interpreter interpreter = Interpreters.new_();

        Result<RubyObject> r = interpret(interpreter, input);
        if (r.err() != null) {
            fail("Expected no error, got " + typeName(r.err()) + ":" + r.err().getMessage());
        }

        assertInstanceOf(Module_.class, r.value(),
                "Expected evaluated return to be a object.Module, got " + typeName(r.value()));
    }

    // go: interpreter.TestInterpretModules
    @org.junit.jupiter.api.Order(3)
    @Test
    void testInterpretModules() throws Exception {
        sub("evaluate module object", () -> {
            String input = "\n\t\tmodule Foo\n\t\t\tdef foo\n\t\t\t\t3\n\t\t\tend\n\t\tend\n\t\tFoo\n\t\t";
            Interpreter i = Interpreters.new_();
            RubyObject evaluated = mustInterpret(i, input);
            Module_ module = assertInstanceOf(Module_.class, evaluated, "Expected module object, got " + typeName(evaluated));
            assertTrue(module.class_().methods().get("foo").isPresent(), "Expected class object to have method foo");
        });
        sub("self after module definition", () -> {
            String input = "\n\t\tmodule Foo\n\t\t\tdef foo\n\t\t\t\t3\n\t\t\tend\n\t\tend\n\t\tself\n\t\t";
            Interpreter i = Interpreters.new_();
            RubyObject evaluated = mustInterpret(i, input);
            Self self = assertInstanceOf(Self.class, evaluated, "Expected self, got " + typeName(evaluated));
            assertEquals("main", self.name, "Expected main object, got " + self.name);
        });
        sub("module definitions do not overwrite but add", () -> {
            String input = "\n\t\tmodule Foo\n\t\t\tdef foo\n\t\t\t\t3\n\t\t\tend\n\t\tend\n\n\t\tmodule Foo\n\t\t\tdef bar\n\t\t\t\t\"bar\"\n\t\t\tend\n\t\tend\n\n\t\tFoo\n\t\t";
            Interpreter i = Interpreters.new_();
            RubyObject evaluated = mustInterpret(i, input);
            Module_ module = assertInstanceOf(Module_.class, evaluated, "Expected module object, got " + typeName(evaluated));
            assertTrue(module.class_().methods().get("foo").isPresent(), "Expected module object to have method foo");
            assertTrue(module.class_().methods().get("bar").isPresent(), "Expected module object to have method bar");
        });
        sub("nested module definitions", () -> {
            String input = "\n\t\tmodule Foo\n\t\t\tdef foo\n\t\t\t\t3\n\t\t\tend\n\n\t\t\tmodule Bar\n\t\t\t\tdef bar\n\t\t\t\t\t\"bar\"\n\t\t\t\tend\n\t\t\tend\n\t\t\tBar\n\t\tend\n\t\t";
            Interpreter i = Interpreters.new_();
            RubyObject evaluated = mustInterpret(i, input);
            Module_ module = assertInstanceOf(Module_.class, evaluated, "Expected module object, got " + typeName(evaluated));
            assertEquals("Bar", module.inspect(), "Expected module object to stringify to 'Bar'");
            assertTrue(module.class_().methods().get("bar").isPresent(), "Expected module object to have method bar");
        });
        sub("nested module definitions are scoped to the inner module", () -> {
            String input = "\n\t\tmodule Foo\n\t\t\tmodule Bar\n\t\t\tend\n\t\tend\n\t\tBar\n\t\t";
            Interpreter i = Interpreters.new_();
            Result<RubyObject> r = interpret(i, input);
            assertNotNull(r.err(), "Expected error, got nil");
            RuntimeException expected = Objects.newUninitializedConstantNameError("Bar");
            assertEquals(expected.getMessage(), cause(r.err()).getMessage(),
                    "Expected error to equal " + typeName(expected) + ":" + expected.getMessage() + ", got " + typeName(r.err()));
        });
    }

    // go: interpreter.TestInterpretClasses
    @org.junit.jupiter.api.Order(4)
    @Test
    void testInterpretClasses() throws Exception {
        sub("evaluate class object", () -> {
            String input = "\n\t\tclass Foo\n\t\t\tdef foo\n\t\t\t\t3\n\t\t\tend\n\t\tend\n\t\tFoo\n\t\t";
            Interpreter i = Interpreters.new_();
            RubyObject evaluated = mustInterpret(i, input);
            RubyClassObject classObject = assertInstanceOf(RubyClassObject.class, evaluated, "Expected class object, got " + typeName(evaluated));
            assertTrue(classObject.methods().get("foo").isPresent(), "Expected class object to have method foo");
        });
        sub("self after class definition", () -> {
            String input = "\n\t\tclass Foo\n\t\t\tdef foo\n\t\t\t\t3\n\t\t\tend\n\t\tend\n\t\tself\n\t\t";
            Interpreter i = Interpreters.new_();
            RubyObject evaluated = mustInterpret(i, input);
            Self self = assertInstanceOf(Self.class, evaluated, "Expected self, got " + typeName(evaluated));
            assertEquals("main", self.name, "Expected main object, got " + self.name);
        });
        sub("class definitions do not overwrite but add", () -> {
            String input = "\n\t\tclass Foo\n\t\t\tdef foo\n\t\t\t\t3\n\t\t\tend\n\t\tend\n\n\t\tclass Foo\n\t\t\tdef bar\n\t\t\t\t\"bar\"\n\t\t\tend\n\t\tend\n\n\t\tFoo\n\t\t";
            Interpreter i = Interpreters.new_();
            RubyObject evaluated = mustInterpret(i, input);
            RubyClassObject classObject = assertInstanceOf(RubyClassObject.class, evaluated, "Expected class object, got " + typeName(evaluated));
            assertTrue(classObject.methods().get("foo").isPresent(), "Expected class object to have method foo");
            assertTrue(classObject.methods().get("bar").isPresent(), "Expected class object to have method bar");
        });
        sub("nested class definitions", () -> {
            String input = "\n\t\tclass Foo\n\t\t\tdef foo\n\t\t\t\t3\n\t\t\tend\n\n\t\t\tclass Bar\n\t\t\t\tdef bar\n\t\t\t\t\t\"bar\"\n\t\t\t\tend\n\t\t\tend\n\t\t\tBar\n\t\tend\n\t\t";
            Interpreter i = Interpreters.new_();
            RubyObject evaluated = mustInterpret(i, input);
            RubyClassObject classObject = assertInstanceOf(RubyClassObject.class, evaluated, "Expected class object, got " + typeName(evaluated));
            assertEquals("Bar", classObject.inspect(), "Expected class object to stringify to 'Bar'");
            assertTrue(classObject.methods().get("bar").isPresent(), "Expected class object to have method bar");
        });
        sub("nested class definitions are scoped to the inner class", () -> {
            String input = "\n\t\tclass Foo\n\t\t\tclass Bar\n\t\t\tend\n\t\tend\n\t\tBar\n\t\t";
            Interpreter i = Interpreters.new_();
            Result<RubyObject> r = interpret(i, input);
            assertNotNull(r.err(), "Expected error, got nil");
            RuntimeException expected = Objects.newUninitializedConstantNameError("Bar");
            assertEquals(expected.getMessage(), cause(r.err()).getMessage(),
                    "Expected error to equal " + typeName(expected) + ":" + expected.getMessage() + ", got " + typeName(r.err()));
        });
    }

    // go: interpreter.TestMainMethodCalls
    @org.junit.jupiter.api.Order(6)
    @ParameterizedTest(name = "{0}")
    @MethodSource("mainMethodCallsCases")
    void testMainMethodCalls(String name, String input, long expected) throws Exception {
        Interpreter i = Interpreters.new_();

        Result<RubyObject> r = interpret(i, input);
        if (r.err() != null) {
            fail("Expected no error, got " + typeName(r.err()) + ":" + r.err().getMessage());
        }
        Integer_ integer = assertInstanceOf(Integer_.class, r.value(),
                "Expected evaluated value to be *object.Integer, got " + typeName(r.value()));

        assertEquals(expected, integer.value, "Expected result to equal " + expected + ", got " + integer.value);
    }

    static Stream<Arguments> mainMethodCallsCases() {
        return Stream.of(
                Arguments.of("method with arguments", "\n\t\tdef add x, y\n\t\t\tx + y\n\t\tend\n\n\t\tadd 7, 3\n\t\t", 10L),
                Arguments.of("method with arguments and block", "\n\t\tdef add x, y\n\t\t\tyield x + y\n\t\tend\n\n\t\tadd 7, 3 { |sum| sum - 5 }\n\t\t", 5L),
                Arguments.of("method with arguments and block and __BLOCK__ as local variable", "\n\t\tdef add x, y\n\t\t\t__BLOCK__ = 3\n\t\t\tyield x + y\n\t\tend\n\n\t\tadd 7, 3 { |sum| sum - 5 }\n\t\t", 5L));
    }

    // go: interpreter.TestMethodBlockLeakage
    @org.junit.jupiter.api.Order(7)
    @Test
    void testMethodBlockLeakage() throws Exception {
        sub("main methods", () -> {
            String input = "\n\t\tdef add x, y\n\t\tyield x + y\n\t\tend\n\n\t\tdef sub x, y\n\t\tyield x - y\n\t\tend\n\n\t\tadd 7, 3 { |sum| sum - 5 }\n\n\t\tsub 10, 4\n\t\t";
            Interpreter i = Interpreters.new_();
            Result<RubyObject> r = interpret(i, input);
            RuntimeException expected = Objects.newNoBlockGivenLocalJumpError();
            assertTrue(deepEqual(expected, cause(r.err())), "Expected error to equal " + expected + ", got " + r.err());
        });
        sub("custom class methods", () -> {
            String input = "\n\t\tclass Foo\n\t\t\tdef add x, y\n\t\t\tyield x + y\n\t\t\tend\n\n\t\t\tdef sub x, y\n\t\t\tyield x - y\n\t\t\tend\n\t\tend\n\n\t\tfoo = Foo.new\n\n\t\tfoo.add 7, 3 { |sum| sum - 5 }\n\n\t\tfoo.sub 10, 4\n\t\t";
            Interpreter i = Interpreters.new_();
            Result<RubyObject> r = interpret(i, input);
            RuntimeException expected = Objects.newNoBlockGivenLocalJumpError();
            assertTrue(deepEqual(expected, cause(r.err())), "Expected error to equal " + expected + ", got " + r.err());
        });
    }

    // go: interpreter.TestKernelTap
    @org.junit.jupiter.api.Order(8)
    @Test
    void testKernelTap() throws Exception {
        String input = "\n\t\tx = []\n\t\tx.tap {|z|z.push(true)}\n\t";
        Interpreter i = Interpreters.new_();

        Result<RubyObject> r = interpret(i, input);
        if (r.err() != null) {
            fail("Expected no error, got " + typeName(r.err()) + ":" + r.err().getMessage());
        }

        Array expected = new Array();
        expected.elements = new ArrayList<>(List.of(Objects.TRUE));
        assertTrue(deepEqual(expected, r.value()), "Expected result to equal " + expected + ", got " + r.value());
    }

    // go: interpreter.TestLoadPath
    @org.junit.jupiter.api.Order(5)
    @Test
    void testLoadPath() throws Exception {
        byte[] content = "$foo = 12".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Path tmpDir = Files.createTempDirectory("example");
        try {
            String tmpAbsPath = tmpDir.toString() + "/example.rb";
            Files.write(Path.of(tmpAbsPath), content);
            String tmpBase = "example.rb";

            sub("load absolute file", () -> {
                String input = "\n\t\trequire '" + tmpAbsPath + "'\n\t\t$foo\n\t\t";
                Interpreter i = Interpreters.new_();
                Result<RubyObject> r = interpret(i, input);
                if (r.err() != null) {
                    fail("Expected no error, got " + typeName(r.err()) + ":" + r.err().getMessage());
                }
            });
            sub("load outside the load path", () -> {
                String input = "\n\t\trequire '" + tmpBase + "'\n\t\t$foo\n\t\t";
                Interpreter i = Interpreters.new_();
                Result<RubyObject> r = interpret(i, input);
                RuntimeException expected = Objects.newNoSuchFileLoadError(tmpBase);
                assertTrue(deepEqual(expected, cause(r.err())), "Expected err to equal " + expected + " got " + r.err());
            });
            sub("load within the load path", () -> {
                String input = "\n\t\t$:.push '" + tmpAbsPath + "'\n\n\t\trequire '" + tmpBase + "'\n\t\t$foo\n\t\t";
                Interpreter i = Interpreters.new_();
                Result<RubyObject> r = interpret(i, input);
                if (r.err() != null) {
                    fail("Expected no error, got " + typeName(r.err()) + ":" + r.err().getMessage());
                }
            });
        } finally {
            try (var s = Files.walk(tmpDir)) {
                s.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            }
        }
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
