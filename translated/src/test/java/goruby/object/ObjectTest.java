package goruby.object;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import goruby.ast.Assignment;
import goruby.ast.BlockStatement;
import goruby.ast.ClassExpression;
import goruby.ast.ExpressionStatement;
import goruby.ast.Identifier;
import goruby.ast.IntegerLiteral;
import goruby.ast.ModuleExpression;
import goruby.ast.Node;
import goruby.ast.Program;
import goruby.ast.Statement;
import goruby.parser.Parsers;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.RecordComponent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ObjectTest {

    // ------------------------------------------------------------------
    // helpers that are not part of the Go originals
    // ------------------------------------------------------------------

    @FunctionalInterface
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

    /** Go fmt `%p`: "0x" + lowercase hex of the identity hash code. */
    static String ptr(Object o) {
        return "0x" + Integer.toHexString(System.identityHashCode(o));
    }

    static CallContext_ ctx(RubyObject receiver) {
        CallContext_ c = new CallContext_();
        c.receiver = receiver;
        return c;
    }

    static CallContext_ ctx(RubyObject receiver, Environment env) {
        CallContext_ c = ctx(receiver);
        c.env = env;
        return c;
    }

    static CallContext_ ctx(
            RubyObject receiver, Environment env, BiFunction<Node, Environment, RubyObject> eval) {
        CallContext_ c = ctx(receiver, env);
        c.eval = eval;
        return c;
    }

    // struct literal helpers (&String{Value: v} etc.), no project code involved

    static String_ str(String v) {
        String_ s = new String_();
        s.value = v;
        return s;
    }

    static Integer_ integer(long v) {
        Integer_ i = new Integer_();
        i.value = v;
        return i;
    }

    static Symbol sym(String v) {
        Symbol s = new Symbol();
        s.value = v;
        return s;
    }

    static Array arr(RubyObject... elements) {
        Array a = new Array();
        a.elements = new ArrayList<>(Arrays.asList(elements));
        return a;
    }

    static Exception_ exc(String message) {
        Exception_ e = new Exception_();
        e.message = message;
        return e;
    }

    static StandardError stdErr(String message) {
        StandardError e = new StandardError();
        e.message = message;
        return e;
    }

    static Self self(RubyObject o, String name) {
        Self s = new Self();
        s.rubyObject = o;
        s.name = name;
        return s;
    }

    /** &environment{store: {k1: v1, ...}, outer: outer} */
    static Environment_ envOf(Environment_ outer, Object... kv) {
        Environment_ e = new Environment_();
        e.store = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            e.store.put((String) kv[i], (RubyObject) kv[i + 1]);
        }
        e.outer = outer;
        return e;
    }

    /** &class{name, instanceMethods, superClass} */
    static Class_ classOf(String name, SettableMethodSet instanceMethods, RubyClass superClass) {
        Class_ c = new Class_();
        c.name = name;
        c.instanceMethods = instanceMethods;
        c.superClass = superClass;
        return c;
    }

    static Map<String, RubyMethod> methodMap(Object... kv) {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], (RubyMethod) kv[i + 1]);
        }
        return m;
    }

    static LocalVariableGuard guard(Environment_ embedded, Environment_ localVariables) {
        LocalVariableGuard g = new LocalVariableGuard();
        g.environment = embedded;
        g.localVariables = localVariables;
        return g;
    }

    static ExpressionStatement exprStmt(goruby.ast.Expression e) {
        ExpressionStatement s = new ExpressionStatement();
        s.expression = e;
        return s;
    }

    static BlockStatement block(Statement... statements) {
        BlockStatement b = new BlockStatement();
        b.statements = new ArrayList<>(Arrays.asList(statements));
        return b;
    }

    static goruby.ast.FunctionParameter astParam(String name) {
        goruby.ast.FunctionParameter p = new goruby.ast.FunctionParameter();
        Identifier id = new Identifier();
        id.value = name;
        p.name = id;
        return p;
    }

    static FunctionParameter param(String name, RubyObject default_) {
        FunctionParameter p = new FunctionParameter();
        p.name = name;
        p.default_ = default_;
        return p;
    }

    static List<FunctionParameter> params(FunctionParameter... ps) {
        return new ArrayList<>(Arrays.asList(ps));
    }

    static List<RubyObject> list(RubyObject... os) {
        return new ArrayList<>(Arrays.asList(os));
    }

    static RubyObject[] args(RubyObject... os) {
        return os;
    }

    /** Fixture files the Go tests find in ./fixtures (relative to the working directory). */
    static void ensureFixtures() throws IOException {
        Path dir = Path.of("fixtures");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("testfile.rb"), "x = 5\n");
        Files.writeString(dir.resolve("testfile_constants.rb"), "module A\n\nend\n\nclass B\n\nend\n");
        Files.writeString(dir.resolve("testfile_name_error.rb"), "y\n");
        Files.writeString(dir.resolve("testfile_syntax_error.rb"), "def foo\n  3\n");
    }

    /** filepath.Abs: absolute, cleaned path. */
    static String abs(String p) {
        return Path.of(p).toAbsolutePath().normalize().toString();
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

    private static String describe(Throwable e) {
        if (e == null) {
            return "<nil>";
        }
        return e.getClass().getSimpleName() + (e instanceof RubyObject ? "" : ":" + e.getMessage());
    }

    // ------------------------------------------------------------------
    // helpers of the Go test files
    // ------------------------------------------------------------------

    // go: object.mustCall
    static RubyObject mustCall(Supplier<RubyObject> f) {
        // Go panics on an error; here the thrown error propagates
        return f.get();
    }

    // go: object.checkError
    static void checkError(Throwable actual, Throwable expected) {
        assertTrue(
                deepEqual(expected, actual),
                () -> "Expected error to equal\n" + describe(expected) + "\n\tgot\n" + describe(actual));
    }

    // go: object.checkResult
    static void checkResult(RubyObject actual, RubyObject expected) {
        assertTrue(
                deepEqual(expected, actual),
                () -> "Expected result to equal " + toString(expected) + ", got " + toString(actual));
    }

    // go: object.toString
    static String toString(RubyObject obj) {
        if (obj == null) {
            return "nil";
        }
        return obj.inspect();
    }

    // go: object.testRubyObject
    static final class TestRubyObject implements RubyObject {
        RubyClassObject class_;
        String name = "";

        // go: object.testRubyObject.Type
        @Override
        public Type type() {
            return new Type("TEST_OBJECT");
        }

        // go: object.testRubyObject.Inspect
        @Override
        public String inspect() {
            return "TEST OBJECT";
        }

        // go: object.testRubyObject.Class
        @Override
        public RubyClass class_() {
            if (class_ != null) {
                return class_;
            }
            return Objects.objectClass;
        }
    }

    static TestRubyObject testObj(RubyClassObject class_) {
        TestRubyObject t = new TestRubyObject();
        t.class_ = class_;
        return t;
    }

    /** Shared tail of the "methods" tests: all elements symbols, same count, same names ignoring order. */
    static void checkMethodNames(Array array, String... expected) {
        List<String> methods = new ArrayList<>();
        for (int i = 0; i < array.elements.size(); i++) {
            RubyObject elem = array.elements.get(i);
            assertInstanceOf(Symbol.class, elem, "Expected all elements to be symbols at index " + i);
            methods.add(elem.inspect());
        }
        assertEquals(expected.length, array.elements.size(), "Expected " + expected.length + " items");
        List<String> expectedMethods = new ArrayList<>(Arrays.asList(expected));
        Collections.sort(expectedMethods);
        Collections.sort(methods);
        assertEquals(expectedMethods, methods, "Expected methods to equal");
    }

    /** One row of the arguments/result/err tables of the arithmetic and comparison tests. */
    record OpCase(RubyObject[] arguments, RubyObject result, RuntimeException err) {}

    static void runOpCases(Objects.MethodFn fn, Supplier<RubyObject> receiver, OpCase... cases) {
        for (OpCase testCase : cases) {
            CallContext_ context = ctx(receiver.get());

            Result<RubyObject> r = call(() -> fn.apply(context, testCase.arguments()));

            checkError(r.err(), testCase.err());

            checkResult(r.value(), testCase.result());
        }
    }

    static OpCase opCase(RubyObject[] arguments, RubyObject result, RuntimeException err) {
        return new OpCase(arguments, result, err);
    }

    // ------------------------------------------------------------------
    // array_test.go
    // ------------------------------------------------------------------

    // go: object.TestArrayPush
    @org.junit.jupiter.api.Order(1)
    @Test
    void testArrayPush() throws Exception {
        sub("one argument", () -> {
            Array array = new Array();
            Environment env = Objects.newEnvironment();
            CallContext_ context = ctx(array, env);

            Result<RubyObject> r = call(() -> Objects.arrayPush(context, integer(17)));

            checkError(r.err(), null);

            Array expectedResult = arr(integer(17));

            checkResult(r.value(), expectedResult);

            assertTrue(deepEqual(expectedResult, array), "Expected array to equal expectedResult");
        });
        sub("more than one argument", () -> {
            Array array = new Array();
            Environment env = Objects.newEnvironment();
            CallContext_ context = ctx(array, env);

            Result<RubyObject> r =
                    call(() -> Objects.arrayPush(context, integer(17), Objects.NIL, Objects.TRUE, Objects.FALSE));

            checkError(r.err(), null);

            Array expectedResult = arr(integer(17), Objects.NIL, Objects.TRUE, Objects.FALSE);

            checkResult(r.value(), expectedResult);

            assertTrue(deepEqual(expectedResult, array), "Expected array to equal expectedResult");
        });
    }

    // go: object.TestArrayUnshift
    @org.junit.jupiter.api.Order(2)
    @Test
    void testArrayUnshift() throws Exception {
        sub("one argument", () -> {
            Array array = arr(str("first element"));
            Environment env = Objects.newEnvironment();
            CallContext_ context = ctx(array, env);

            Result<RubyObject> r = call(() -> Objects.arrayUnshift(context, integer(17)));

            checkError(r.err(), null);

            Array expectedResult = arr(integer(17), str("first element"));

            checkResult(r.value(), expectedResult);

            assertTrue(deepEqual(expectedResult, array), "Expected array to equal expectedResult");
        });
        sub("more than one argument", () -> {
            Array array = arr(str("first element"));
            Environment env = Objects.newEnvironment();
            CallContext_ context = ctx(array, env);

            Result<RubyObject> r =
                    call(() -> Objects.arrayUnshift(context, integer(17), Objects.NIL, Objects.TRUE, Objects.FALSE));

            checkError(r.err(), null);

            Array expectedResult =
                    arr(integer(17), Objects.NIL, Objects.TRUE, Objects.FALSE, str("first element"));

            checkResult(r.value(), expectedResult);

            assertTrue(deepEqual(expectedResult, array), "Expected array to equal expectedResult");
        });
    }

    // ------------------------------------------------------------------
    // basic_object_test.go
    // ------------------------------------------------------------------

    // go: object.TestBasicObjectMethodMissing
    @org.junit.jupiter.api.Order(3)
    @Test
    void testBasicObjectMethodMissing() {
        CallContext_ context = ctx(Objects.NIL);
        Result<RubyObject> r = call(() -> Objects.basicObjectMethodMissing(context, sym("foo")));

        checkResult(r.value(), null);

        NoMethodError expected = Objects.newNoMethodError(Objects.NIL, "foo");

        checkError(r.err(), expected);
    }

    // go: object.TestBasicObjectInitialize
    @org.junit.jupiter.api.Order(4)
    @Test
    void testBasicObjectInitialize() {
        ClassInstance instance = new ClassInstance();
        instance.class_ = Objects.basicObjectClass;
        CallContext_ context = ctx(self(instance, "BasicObject"));

        Result<RubyObject> r = call(() -> Objects.basicObjectInitialize(context));

        checkError(r.err(), null);

        checkResult(r.value(), context.receiver());
    }

    // ------------------------------------------------------------------
    // boolean_test.go
    // ------------------------------------------------------------------

    // go: object.TestBoolean_hashKey
    @org.junit.jupiter.api.Order(5)
    @Test
    void testBooleanHashKey() {
        Boolean_ hello1 = new Boolean_();
        hello1.value = true;
        Boolean_ hello2 = new Boolean_();
        hello2.value = true;
        Boolean_ diff1 = new Boolean_();
        diff1.value = false;
        Boolean_ diff2 = new Boolean_();
        diff2.value = false;

        assertEquals(hello2.hashKey(), hello1.hashKey(), "strings with same content have different hash keys");

        assertEquals(diff2.hashKey(), diff1.hashKey(), "strings with same content have different hash keys");

        assertNotEquals(diff1.hashKey(), hello1.hashKey(), "strings with different content have same hash keys");
    }

    // go: object.TestBooleanEq
    @org.junit.jupiter.api.Order(6)
    @Test
    void testBooleanEq() {
        runOpCases(
                Objects::booleanEq,
                () -> Objects.TRUE,
                opCase(args(Objects.FALSE), Objects.FALSE, null),
                opCase(args(Objects.TRUE), Objects.TRUE, null),
                opCase(args(str("")), Objects.FALSE, null),
                opCase(args(integer(0)), Objects.FALSE, null));
    }

    // go: object.TestBooleanNeq
    @org.junit.jupiter.api.Order(7)
    @Test
    void testBooleanNeq() {
        runOpCases(
                Objects::booleanNeq,
                () -> Objects.TRUE,
                opCase(args(Objects.FALSE), Objects.TRUE, null),
                opCase(args(Objects.TRUE), Objects.FALSE, null),
                opCase(args(str("")), Objects.TRUE, null),
                opCase(args(integer(0)), Objects.TRUE, null));
    }

    // ------------------------------------------------------------------
    // class_test.go
    // ------------------------------------------------------------------

    // go: object.TestNewClass
    @org.junit.jupiter.api.Order(8)
    @Test
    void testNewClass() throws Exception {
        sub("full constructor use", () -> {
            RubyClassObject superClass = Objects.arrayClass;
            Environment env = Objects.newEnvironment();

            RubyClassObject classObject = Objects.newClass("Abc", superClass, env);

            Class_ class_ = assertInstanceOf(Class_.class, classObject, "Expected returned object to be a class");

            SettableMethodSet expectedInstanceMethodSet = Objects.newMethodSet(new LinkedHashMap<>());
            assertTrue(
                    deepEqual(expectedInstanceMethodSet, class_.instanceMethods),
                    "Expected class.instanceMethods to equal expectedInstanceMethodSet");

            assertTrue(
                    deepEqual(superClass, class_.superClass), "Expected class.superClass to equal superClass");

            SettableMethodSet expectedClassMethodSet = Objects.newMethodSet(new LinkedHashMap<>());
            MethodSet actualClassMethods = class_.class_.methods();
            assertTrue(
                    deepEqual(expectedClassMethodSet, actualClassMethods),
                    "Expected class.class.Methods to equal expectedClassMethodSet");
        });
        sub("missing env", () -> {
            RubyClassObject superClass = Objects.arrayClass;

            RubyClassObject classObject = Objects.newClass("Abc", superClass, null);

            Class_ class_ = assertInstanceOf(Class_.class, classObject, "Expected returned object to be a class");

            SettableMethodSet expectedInstanceMethodSet = Objects.newMethodSet(new LinkedHashMap<>());
            assertTrue(
                    deepEqual(expectedInstanceMethodSet, class_.instanceMethods),
                    "Expected class.instanceMethods to equal expectedInstanceMethodSet");
        });
    }

    // go: object.TestClassInspect
    @org.junit.jupiter.api.Order(9)
    @Test
    void testClassInspect() {
        Class_ context = new Class_();
        context.name = "Foo";

        String actual = context.inspect();

        String expected = "Foo";

        assertEquals(expected, actual, "Expected Inspect to equal \"Foo\"");
    }

    // go: object.TestClass_hashKey
    @org.junit.jupiter.api.Order(10)
    @Test
    void testClassHashKey() {
        Class_ hello1 = new Class_();
        hello1.name = "Hello World";
        Class_ hello2 = new Class_();
        hello2.name = "Hello World";
        Class_ diff1 = new Class_();
        diff1.name = "My name is johnny";
        Class_ diff2 = new Class_();
        diff2.name = "My name is johnny";

        assertEquals(hello2.hashKey(), hello1.hashKey(), "strings with same content have different hash keys");

        assertEquals(diff2.hashKey(), diff1.hashKey(), "strings with same content have different hash keys");

        assertNotEquals(diff1.hashKey(), hello1.hashKey(), "strings with different content have same hash keys");
    }

    // go: object.TestClassInstanceInspect
    @org.junit.jupiter.api.Order(11)
    @Test
    void testClassInstanceInspect() {
        ClassInstance context = new ClassInstance();
        context.class_ = classOf("Foo", null, null);

        String actual = context.inspect();

        String expected = "#<Foo:" + ptr(context) + ">";

        assertEquals(expected, actual, "Expected Inspect to equal expected");
    }

    // go: object.TestClassClass
    @org.junit.jupiter.api.Order(12)
    @Test
    void testClassClass() {
        Class_ clazz = new Class_();

        Class_ context = new Class_();
        context.class_ = clazz;

        RubyClass actual = context.class_();

        Class_ expected = clazz;

        assertTrue(deepEqual(expected, actual), "Expected Class to equal clazz");
    }

    // go: object.TestClassSuperClass
    @org.junit.jupiter.api.Order(13)
    @Test
    void testClassSuperClass() {
        Class_ context = new Class_();
        context.superClass = Objects.basicObjectClass;

        RubyClass actual = context.superClass();

        RubyClassObject expected = Objects.basicObjectClass;

        assertTrue(deepEqual(expected, actual), "Expected SuperClass to equal basicObjectClass");
    }

    // go: object.TestClassMethods
    @org.junit.jupiter.api.Order(14)
    @Test
    void testClassMethods() {
        Map<String, RubyMethod> contextMethods = methodMap("a_method", null);

        Class_ context = new Class_();
        context.instanceMethods = Objects.newMethodSet(contextMethods);

        MethodSet actual = context.methods();

        SettableMethodSet expected = Objects.newMethodSet(contextMethods);

        assertTrue(deepEqual(expected, actual), "Expected Methods to equal expected");
    }

    // go: object.TestClassType
    @org.junit.jupiter.api.Order(15)
    @Test
    void testClassType() {
        Class_ context = new Class_();

        Type actual = context.type();

        Type expected = Type.CLASS_OBJ;

        assertEquals(expected, actual, "Expected Type to equal CLASS_OBJ");
    }

    // go: object.TestClassSuperclass
    @org.junit.jupiter.api.Order(16)
    @Test
    void testClassSuperclass() throws Exception {
        sub("anything else than BasicObject", () -> {
            Class_ receiver = new Class_();
            receiver.superClass = Objects.objectClass;
            CallContext_ context = ctx(receiver);

            Result<RubyObject> r = call(() -> Objects.classSuperclass(context));
            assertNull(r.err(), "Expected no error");

            assertInstanceOf(Class_.class, r.value(), "Expected Class object");
        });
        sub("BasicObject", () -> {
            CallContext_ context = ctx(Objects.basicObjectClass);

            Result<RubyObject> r = call(() -> Objects.classSuperclass(context));
            assertNull(r.err(), "Expected no error");

            assertInstanceOf(NilObject.class, r.value(), "Expected Nil object");
        });
        sub("Eigenclass", () -> {
            Class_ receiver = new Class_();
            receiver.superClass = Objects.newEigenclass(Objects.objectClass, null);
            CallContext_ context = ctx(receiver);

            Result<RubyObject> r = call(() -> Objects.classSuperclass(context));
            assertNull(r.err(), "Expected no error");

            assertInstanceOf(Eigenclass.class, r.value(), "Expected eigenClass object");
        });
    }

    // go: object.TestClassNew
    @org.junit.jupiter.api.Order(17)
    @Test
    void testClassNew() {
        CallContext[] initializeContext = new CallContext[1];
        RubyObject[][] initializeArgs = new RubyObject[1][];
        int[] callCount = {0};
        Objects.MethodFn initializeStub = (c, a) -> {
            callCount[0]++;
            initializeContext[0] = c;
            initializeArgs[0] = a;
            return c.receiver();
        };
        Class_ fooClass = Objects.newClass(
                "Foo",
                Objects.objectClass,
                methodMap("initialize", Objects.privateMethod(initializeStub)),
                null,
                Objects.defaultBuilder);
        Environment env = Objects.newEnvironment();
        env.set("Class", Objects.classClass);
        env.set("Foo", fooClass);
        CallContext_ context = ctx(fooClass, env, (n, e) -> null);

        RubyObject[] args = {str("foo"), sym("bar"), integer(7)};

        Result<RubyObject> r = call(() -> Objects.classNew(context, args));
        assertNull(r.err(), "Expected no error");

        ClassInstance instance =
                assertInstanceOf(ClassInstance.class, r.value(), "Expected classInstance object");

        assertTrue(
                deepEqual(instance.class_, context.receiver),
                "Expected instance.class to equal context.receiver");
        assertEquals(1, callCount[0], "Expected `initialize` of Foo class to be called once");

        assertTrue(deepEqual(args, initializeArgs[0]), "Expected initialize args to equal args");

        Self expectedReceiver = self(instance, "Foo");
        assertTrue(
                deepEqual(expectedReceiver, initializeContext[0].receiver()),
                "Expected initialize context receiver to equal expectedReceiver");

        assertTrue(
                deepEqual(context.env(), initializeContext[0].env()),
                "Expected initialize context env to equal context env");
    }

    // go: object.TestClassInitialize
    @org.junit.jupiter.api.Order(18)
    @Test
    void testClassInitialize() {
        Environment env = Objects.newEnvironment();
        ClassInstance receiver = new ClassInstance();
        receiver.class_ = classOf("Foo", null, null);
        CallContext_ context = ctx(receiver, env);

        Result<RubyObject> r = call(() -> Objects.classInitialize(context, str("foo"), sym("bar"), integer(7)));
        assertNull(r.err(), "Expected no error");

        ClassInstance instance =
                assertInstanceOf(ClassInstance.class, r.value(), "Expected classInstance object");

        assertTrue(deepEqual(instance, context.receiver()), "Expected instance to equal context.Receiver()");
    }

    // ------------------------------------------------------------------
    // environment_test.go
    // ------------------------------------------------------------------

    // go: object.TestEnvStat
    @org.junit.jupiter.api.Order(19)
    @Test
    void testEnvStat() throws Exception {
        sub("top level env", () -> {
            Integer_ obj = integer(42);

            Environment_ env = envOf(null, "foo", obj);

            Optional<EnvEntryInfo> info = Objects.envStat(env, obj);

            assertTrue(info.isPresent(), "Expected obj to be found in env");

            String expectedName = "foo";
            Environment_ expectedEnv = env;

            assertEquals(expectedName, info.get().name(), "Expected info.Name to equal \"foo\"");

            assertSame(expectedEnv, info.get().env(), "Expected env to equal info.Env()");
        });
        sub("two level nested", () -> {
            Integer_ obj = integer(42);

            Environment_ root = envOf(null, "foo", obj);
            Environment_ outer = envOf(root);
            Environment_ env = envOf(outer);

            Optional<EnvEntryInfo> info = Objects.envStat(env, obj);

            assertTrue(info.isPresent(), "Expected obj to be found in env");

            String expectedName = "foo";
            Environment_ expectedEnv = root;

            assertEquals(expectedName, info.get().name(), "Expected info.Name to equal \"foo\"");

            assertSame(expectedEnv, info.get().env(), "Expected env to equal info.Env()");
        });
        sub("two level nested same value with different keys", () -> {
            Integer_ obj = integer(42);

            Environment_ root = envOf(null, "foo", obj);
            Environment_ outer = envOf(root, "bar", obj);
            Environment_ env = envOf(outer);

            Optional<EnvEntryInfo> info = Objects.envStat(env, obj);

            assertTrue(info.isPresent(), "Expected obj to be found in env");

            String expectedName = "bar";
            Environment_ expectedEnv = outer;

            assertEquals(expectedName, info.get().name(), "Expected info.Name to equal \"bar\"");

            assertSame(expectedEnv, info.get().env(), "Expected env to equal info.Env()");
        });
        sub("two level nested overshadowed key", () -> {
            Integer_ obj = integer(42);

            Environment_ root = envOf(null, "foo", obj);
            Environment_ outer = envOf(root, "foo", Objects.TRUE);
            Environment_ env = envOf(outer);

            Optional<EnvEntryInfo> info = Objects.envStat(env, obj);

            assertTrue(info.isPresent(), "Expected obj to be found in env");

            String expectedName = "foo";
            Environment_ expectedEnv = root;

            assertEquals(expectedName, info.get().name(), "Expected info.Name to equal \"foo\"");

            assertSame(expectedEnv, info.get().env(), "Expected env to equal info.Env()");
        });
        sub("two level nested not found", () -> {
            Integer_ obj = integer(42);

            Environment_ root = envOf(null, "foo", Objects.FALSE);
            Environment_ outer = envOf(root, "bar", Objects.TRUE);
            Environment_ env = envOf(outer);

            Optional<EnvEntryInfo> info = Objects.envStat(env, obj);

            assertFalse(info.isPresent(), "Expected obj not to be found in env");
        });
    }

    // go: object.TestEnvironmentSet
    @org.junit.jupiter.api.Order(20)
    @Test
    void testEnvironmentSet() {
        Environment_ env = envOf(null);

        env.set("foo", Objects.NIL);

        assertTrue(env.store.containsKey("foo"), "Expected store to contain 'foo'");
        RubyObject val = env.store.get("foo");

        assertSame(Objects.NIL, val, "Expected value to equal NIL");
    }

    // go: object.TestEnvironmentSetGlobal
    @org.junit.jupiter.api.Order(21)
    @Test
    void testEnvironmentSetGlobal() throws Exception {
        sub("toplevel env", () -> {
            Environment_ env = envOf(null);

            env.setGlobal("$foo", Objects.NIL);

            assertTrue(env.store.containsKey("$foo"), "Expected store to contain '$foo'");
            RubyObject val = env.store.get("$foo");

            assertSame(Objects.NIL, val, "Expected value to equal NIL");
        });
        sub("inner env one level", () -> {
            Environment_ outer = envOf(null);
            Environment_ env = envOf(outer);

            env.setGlobal("$foo", Objects.NIL);

            assertFalse(env.store.containsKey("$foo"), "Expected env store to not contain '$foo'");

            assertTrue(outer.store.containsKey("$foo"), "Expected outer store to contain '$foo'");
            RubyObject val = outer.store.get("$foo");

            assertSame(Objects.NIL, val, "Expected value to equal NIL");
        });
        sub("inner env two level", () -> {
            Environment_ root = envOf(null);
            Environment_ outer = envOf(root);
            Environment_ env = envOf(outer);

            env.setGlobal("$foo", Objects.NIL);

            assertFalse(env.store.containsKey("$foo"), "Expected env store to not contain '$foo'");

            assertFalse(outer.store.containsKey("$foo"), "Expected outer store to not contain '$foo'");

            assertTrue(root.store.containsKey("$foo"), "Expected root store to contain '$foo'");
            RubyObject val = root.store.get("$foo");

            assertSame(Objects.NIL, val, "Expected value to equal NIL");
        });
    }

    // go: object.TestEnvironmentGet
    @org.junit.jupiter.api.Order(22)
    @Test
    void testEnvironmentGet() throws Exception {
        sub("toplevel env", () -> {
            Environment_ env = envOf(null, "foo", Objects.TRUE);

            Optional<RubyObject> val = env.get("foo");
            assertTrue(val.isPresent(), "Expected store to contain 'foo'");

            assertSame(Objects.TRUE, val.get(), "Expected value to equal TRUE");
        });
        sub("inner env one level", () -> {
            Environment_ outer = envOf(null, "foo", Objects.TRUE);
            Environment_ env = envOf(outer);

            Optional<RubyObject> val = env.get("foo");
            assertTrue(val.isPresent(), "Expected store to contain 'foo'");

            assertSame(Objects.TRUE, val.get(), "Expected value to equal TRUE");
        });
        sub("inner env two level", () -> {
            Environment_ root = envOf(null, "foo", Objects.TRUE);
            Environment_ outer = envOf(root);
            Environment_ env = envOf(outer);

            Optional<RubyObject> val = env.get("foo");
            assertTrue(val.isPresent(), "Expected store to contain 'foo'");

            assertSame(Objects.TRUE, val.get(), "Expected value to equal TRUE");
        });
        sub("inner env two level overridden key", () -> {
            Environment_ root = envOf(null, "foo", Objects.FALSE);
            Environment_ outer = envOf(root, "foo", Objects.TRUE);
            Environment_ env = envOf(outer);

            Optional<RubyObject> val = env.get("foo");
            assertTrue(val.isPresent(), "Expected store to contain 'foo'");

            assertSame(Objects.TRUE, val.get(), "Expected value to equal TRUE");
        });
    }

    // go: object.TestWithScopedLocalVariables
    @org.junit.jupiter.api.Order(23)
    @Test
    void testWithScopedLocalVariables() {
        Environment_ env = envOf(null, "foo", Objects.TRUE, "Bar", Objects.TRUE);

        Environment scopedEnv = Objects.withScopedLocalVariables(env);

        LocalVariableGuard localVarsGuard = assertInstanceOf(
                LocalVariableGuard.class, scopedEnv, "Expected to get a localVariableGuard environent");

        assertTrue(
                deepEqual(env, localVarsGuard.environment), "Expected embedded env to equal env");

        Environment_ expected = envOf(null);

        assertTrue(
                deepEqual(expected, localVarsGuard.localVariables),
                "Expected local variable env to equal expected");
    }

    // go: object.Test_localVariableGuardSet
    @org.junit.jupiter.api.Order(24)
    @Test
    void testLocalVariableGuardSet() throws Exception {
        LocalVariableGuard env = guard(envOf(null), envOf(null));

        sub("local variables", () -> {
            env.set("foo", Objects.TRUE);

            assertFalse(env.environment.get("foo").isPresent(), "Expected embedded env not to contain 'foo'");

            assertTrue(env.localVariables.get("foo").isPresent(), "Expected localVariables env to contain 'foo'");
        });
        sub("instance variables", () -> {
            env.set("@foo", Objects.TRUE);

            assertTrue(env.environment.get("@foo").isPresent(), "Expected embedded env to contain '@foo'");

            assertFalse(
                    env.localVariables.get("@foo").isPresent(),
                    "Expected localVariables env not to contain '@foo'");
        });
        sub("constants", () -> {
            env.set("Foo", Objects.TRUE);

            assertTrue(env.environment.get("Foo").isPresent(), "Expected embedded env to contain 'Foo'");

            assertFalse(
                    env.localVariables.get("Foo").isPresent(), "Expected localVariables env not to contain 'Foo'");
        });
    }

    // go: object.Test_localVariableGuardGet
    @org.junit.jupiter.api.Order(25)
    @Test
    void testLocalVariableGuardGet() throws Exception {
        Environment_ embeddedEnv = envOf(
                null,
                "self", Objects.TRUE,
                "foo", Objects.TRUE,
                "qux", Objects.TRUE,
                "Foo", Objects.TRUE,
                "Qux", Objects.TRUE,
                "@foo", Objects.TRUE);
        LocalVariableGuard env = guard(embeddedEnv, envOf(null, "foo", Objects.FALSE, "bar", Objects.TRUE));

        sub("constants", () -> {
            Optional<RubyObject> val = env.get("Foo");
            assertTrue(val.isPresent(), "Expected env to contain 'Foo'");

            checkResult(Objects.TRUE, val.orElse(null));
        });

        sub("instance variables", () -> {
            Optional<RubyObject> val = env.get("@foo");
            assertTrue(val.isPresent(), "Expected env to contain '@foo'");

            checkResult(Objects.TRUE, val.orElse(null));
        });

        sub("self", () -> {
            Optional<RubyObject> self = env.get("self");
            assertTrue(self.isPresent(), "Expected env to contain 'self'");

            checkResult(Objects.TRUE, self.orElse(null));
        });

        sub("local variables", () -> {
            Optional<RubyObject> val = env.get("foo");
            assertTrue(val.isPresent(), "Expected env to contain 'foo'");

            checkResult(Objects.FALSE, val.orElse(null));

            assertTrue(env.get("bar").isPresent(), "Expected env to contain 'bar'");

            assertFalse(env.get("qux").isPresent(), "Expected env not to contain 'qux'");
        });
    }

    // go: object.Test_localVariableGuardGetAll
    @org.junit.jupiter.api.Order(26)
    @Test
    void testLocalVariableGuardGetAll() {
        Environment_ embeddedEnv = envOf(
                null,
                "foo", Objects.TRUE,
                "qux", Objects.TRUE,
                "Foo", Objects.TRUE,
                "Qux", Objects.TRUE,
                "@foo", Objects.TRUE);
        LocalVariableGuard env = guard(embeddedEnv, envOf(null, "foo", Objects.FALSE, "bar", Objects.TRUE));

        Map<String, RubyObject> result = env.getAll();

        Map<String, RubyObject> expected = new LinkedHashMap<>();
        expected.put("foo", Objects.FALSE);
        expected.put("bar", Objects.TRUE);
        expected.put("qux", Objects.TRUE);
        expected.put("Foo", Objects.TRUE);
        expected.put("Qux", Objects.TRUE);
        expected.put("@foo", Objects.TRUE);

        assertTrue(deepEqual(expected, result), "Expected result to equal expected");
    }

    // go: object.Test_localVariableGuardUnset
    @org.junit.jupiter.api.Order(27)
    @Test
    void testLocalVariableGuardUnset() throws Exception {
        Environment_ embeddedEnv = envOf(
                null,
                "foo", Objects.TRUE,
                "qux", Objects.TRUE,
                "Foo", Objects.TRUE,
                "Qux", Objects.TRUE,
                "@foo", Objects.TRUE);
        LocalVariableGuard env = guard(embeddedEnv, envOf(null, "foo", Objects.FALSE, "bar", Objects.TRUE));

        sub("constants", () -> {
            env.unset("Foo");

            assertFalse(env.get("Foo").isPresent(), "Expected env not to contain 'Foo'");
        });

        sub("instance variables", () -> {
            env.unset("@foo");

            assertFalse(env.get("@foo").isPresent(), "Expected env not to contain '@foo'");
        });

        sub("local variables", () -> {
            env.unset("foo");

            assertFalse(env.get("foo").isPresent(), "Expected env not to contain 'foo'");

            assertTrue(env.environment.get("foo").isPresent(), "Expected embedded env to contain 'foo'");

            env.unset("bar");

            assertFalse(env.get("bar").isPresent(), "Expected env not to contain 'bar'");

            env.unset("qux");

            assertFalse(env.get("qux").isPresent(), "Expected env not to contain 'qux'");

            assertTrue(env.environment.get("qux").isPresent(), "Expected embedded env to contain 'qux'");
        });
    }

    // go: object.Test_localVariableGuardClone
    @org.junit.jupiter.api.Order(28)
    @Test
    void testLocalVariableGuardClone() {
        Environment_ embeddedEnv = envOf(
                null,
                "foo", Objects.TRUE,
                "qux", Objects.TRUE,
                "Foo", Objects.TRUE,
                "Qux", Objects.TRUE,
                "@foo", Objects.TRUE);
        LocalVariableGuard env = guard(embeddedEnv, envOf(null, "foo", Objects.FALSE, "bar", Objects.TRUE));

        Environment result = env.clone();

        Map<String, RubyObject> actual = result.getAll();

        Map<String, RubyObject> expected = new LinkedHashMap<>();
        expected.put("foo", Objects.FALSE);
        expected.put("bar", Objects.TRUE);
        expected.put("qux", Objects.TRUE);
        expected.put("Foo", Objects.TRUE);
        expected.put("Qux", Objects.TRUE);
        expected.put("@foo", Objects.TRUE);

        assertTrue(deepEqual(expected, actual), "Expected result to equal expected");
    }

    // ------------------------------------------------------------------
    // exception_test.go
    // ------------------------------------------------------------------

    // go: object.TestExceptionInitialize
    @org.junit.jupiter.api.Order(29)
    @Test
    void testExceptionInitialize() throws Exception {
        CallContext_ context = ctx(self(new Exception_(), ""), Objects.newMainEnvironment());
        sub("without args", () -> {
            Result<RubyObject> r = call(() -> Objects.exceptionInitialize(context));

            checkError(r.err(), null);

            checkResult(r.value(), exc("Exception"));
        });
        sub("with arg", () -> {
            sub("string", () -> {
                Result<RubyObject> r = call(() -> Objects.exceptionInitialize(context, str("err")));

                checkError(r.err(), null);

                checkResult(r.value(), exc("err"));
            });
            sub("other object", () -> {
                Result<RubyObject> r = call(() -> Objects.exceptionInitialize(context, sym("symbol")));

                checkError(r.err(), null);

                checkResult(r.value(), exc("symbol"));
            });
        });
    }

    // go: object.TestExceptionClassException
    @org.junit.jupiter.api.Order(30)
    @Test
    void testExceptionClassException() throws Exception {
        CallContext_ context = ctx(Objects.exceptionClass, Objects.newMainEnvironment());
        sub("without args", () -> {
            Result<RubyObject> r = call(() -> Objects.exceptionClassException(context));

            checkError(r.err(), null);

            checkResult(r.value(), exc("Exception"));
        });
        sub("with arg", () -> {
            Result<RubyObject> r = call(() -> Objects.exceptionClassException(context, str("err")));

            checkError(r.err(), null);

            checkResult(r.value(), exc("err"));
        });
    }

    // go: object.TestExceptionException
    @org.junit.jupiter.api.Order(31)
    @Test
    void testExceptionException() throws Exception {
        Exception_ contextObject = exc("x");
        CallContext_ context = ctx(contextObject, Objects.newMainEnvironment());
        sub("without args", () -> {
            Result<RubyObject> r = call(() -> Objects.exceptionException(context));

            checkError(r.err(), null);

            assertSame(contextObject, r.value(), "Expected result to pointer equal context");
            checkResult(r.value(), exc("x"));
        });
        sub("with arg", () -> {
            Result<RubyObject> r = call(() -> Objects.exceptionException(context, str("x")));

            checkError(r.err(), null);

            assertSame(contextObject, r.value(), "Expected result to pointer equal context");

            checkResult(r.value(), exc("x"));
        });
        sub("with arg but different message", () -> {
            Result<RubyObject> r = call(() -> Objects.exceptionException(context, str("err")));

            checkError(r.err(), null);

            checkResult(r.value(), exc("err"));
        });
    }

    // go: object.TestExceptionToS
    @org.junit.jupiter.api.Order(32)
    @Test
    void testExceptionToS() {
        Exception_ contextObject = exc("x");
        CallContext_ context = ctx(contextObject, Objects.newMainEnvironment());

        Result<RubyObject> r = call(() -> Objects.exceptionToS(context));

        checkError(r.err(), null);

        checkResult(r.value(), str("x"));
    }

    // ------------------------------------------------------------------
    // file_test.go
    // ------------------------------------------------------------------

    // go: object.TestFileExpandPath
    @org.junit.jupiter.api.Order(33)
    @Test
    void testFileExpandPath() throws Exception {
        sub("one arg flavour", () -> {
            Environment env = Objects.newEnvironment();
            CallContext_ context = ctx(self(Objects.fileClass, "File"), env);
            String_ filename = str("./fixtures/testfile.rb");

            Result<RubyObject> r = call(() -> Objects.fileExpandPath(context, filename));

            checkError(r.err(), null);

            String cwd = System.getProperty("user.dir");
            String_ expected = str(cwd + "/fixtures/testfile.rb");

            checkResult(r.value(), expected);
        });
        sub("two arg flavour", () -> {
            Environment env = Objects.newEnvironment();
            CallContext_ context = ctx(self(Objects.fileClass, "File"), env);
            String_ filename = str("../../main.go");
            String_ dirname = str("object/fixtures/");

            Result<RubyObject> r = call(() -> Objects.fileExpandPath(context, filename, dirname));

            checkError(r.err(), null);

            String cwd = System.getProperty("user.dir");
            String_ expected = str(cwd + "/main.go");

            checkResult(r.value(), expected);
        });
    }

    // go: object.TestFileDirname
    @org.junit.jupiter.api.Order(34)
    @Test
    void testFileDirname() {
        CallContext_ context = ctx(self(Objects.fileClass, "File"), Objects.newEnvironment());
        String_ filename = str("/var/log/foo.log");

        Result<RubyObject> r = call(() -> Objects.fileDirname(context, filename));

        checkError(r.err(), null);

        String_ expected = str("/var/log");

        checkResult(r.value(), expected);
    }

    // ------------------------------------------------------------------
    // ruby_object_test.go
    // ------------------------------------------------------------------

    // go: object.TestFunctionCall
    @org.junit.jupiter.api.Order(73)
    @Test
    void testFunctionCall() throws Exception {
        sub("calls CallContext#Eval with its Body", () -> {
            BlockStatement functionBody = block(exprStmt(intLit(13)));

            Function function = new Function();
            function.body = functionBody;

            Node[] actualEvalNode = new Node[1];
            CallContext_ context = ctx(null, Objects.newMainEnvironment(), (node, env) -> {
                actualEvalNode[0] = node;
                return null;
            });

            mustCall(() -> function.call(context));

            Node expected = functionBody;
            assertTrue(deepEqual(expected, actualEvalNode[0]), "Expected Eval argument to equal functionBody");
        });
        sub("returns any error returned by CallContext#Eval", () -> {
            IllegalStateException evalErr = new IllegalStateException("An error");

            CallContext_ context = ctx(null, Objects.newMainEnvironment(), (n, e) -> {
                throw evalErr;
            });

            Function function = new Function();
            function.parameters = params();

            Result<RubyObject> r = call(() -> function.call(context));

            assertTrue(deepEqual(evalErr, r.err()), "Expected error to equal evalErr");
        });
        sub("uses the function env as env for CallContext#Eval", () -> {
            Environment contextEnv = Objects.newEnvironment();
            contextEnv.set("self", self(integer(42), "context self"));
            contextEnv.set("bar", str("not reachable in Eval"));
            Environment[] evalEnv = new Environment[1];
            CallContext_ context = ctx(null, contextEnv, (node, env) -> {
                evalEnv[0] = env;
                return null;
            });

            Environment functionEnv = Objects.newEnvironment();
            functionEnv.set("foo", sym("bar"));
            Function function = new Function();
            function.parameters = params();
            function.env = functionEnv;

            mustCall(() -> function.call(context));

            {
                Symbol expected = sym("bar");
                Optional<RubyObject> actual = evalEnv[0].get("foo");

                assertTrue(actual.isPresent(), "Expected key 'foo' to be in Eval env");

                assertTrue(deepEqual(expected, actual.get()), "Expected 'foo' to equal expected");
            }

            assertFalse(evalEnv[0].get("bar").isPresent(), "Expected key 'bar' not to be in Eval env");

            {
                Self expected = self(integer(42), "context self");
                RubyObject actual = evalEnv[0].get("self").orElse(null);
                assertTrue(deepEqual(expected, actual), "Expected Eval env self to equal expected");
                assertNotSame(expected, actual, "Expected Eval env self to be a new Self object");
            }
        });
        sub("puts the Call args into the env for CallContext#Eval", () -> {
            Environment contextEnv = Objects.newEnvironment();
            contextEnv.set("self", self(integer(42), "context self"));
            Environment[] evalEnv = new Environment[1];
            CallContext_ context = ctx(null, contextEnv, (node, env) -> {
                evalEnv[0] = env;
                return null;
            });

            sub("without default params", () -> {
                Function function = new Function();
                function.parameters = params(param("foo", null), param("bar", null));

                mustCall(() -> function.call(context, integer(300), sym("sym")));

                {
                    Integer_ expected = integer(300);
                    Optional<RubyObject> actual = evalEnv[0].get("foo");

                    assertTrue(actual.isPresent(), "Expected function parameter \"foo\" to be in Eval env");

                    assertTrue(deepEqual(expected, actual.get()), "Expected result to equal expected");
                }
                {
                    Symbol expected = sym("sym");
                    Optional<RubyObject> actual = evalEnv[0].get("bar");

                    assertTrue(actual.isPresent(), "Expected function parameter \"bar\" to be in Eval env");

                    assertTrue(deepEqual(expected, actual.get()), "Expected result to equal expected");
                }
            });
            sub("with default params", () -> {
                // Go: t.Skip() at the start of this sub-case, nothing is checked
            });
        });
        sub("returns the object returned by CallContext#Eval", () -> {
            sub("vanilla object", () -> {
                CallContext_ context =
                        ctx(null, Objects.newMainEnvironment(), (n, e) -> integer(8));

                Function function = new Function();

                Result<RubyObject> r = call(() -> function.call(context));

                Integer_ expected = integer(8);

                assertTrue(deepEqual(expected, r.value()), "Expected result to equal expected");
            });
            sub("wrapped into a return value", () -> {
                ReturnValue returnValue = new ReturnValue();
                returnValue.value = integer(8);
                CallContext_ context =
                        ctx(null, Objects.newMainEnvironment(), (n, e) -> returnValue);

                Function function = new Function();

                Result<RubyObject> r = call(() -> function.call(context));

                Integer_ expected = integer(8);

                assertTrue(deepEqual(expected, r.value()), "Expected result to equal expected");
            });
        });
        sub("extracts the Call block from the rest of the arguments", () -> {
            Environment contextEnv = Objects.newEnvironment();
            contextEnv.set("self", self(integer(42), "context self"));

            Environment[] evalEnv = new Environment[1];
            CallContext_ context = ctx(null, contextEnv, (node, env) -> {
                evalEnv[0] = env;
                return null;
            });

            Function function = new Function();
            function.parameters = params(param("x", null));

            mustCall(() -> function.call(context, str("the x value"), new Proc()));

            int actual = evalEnv[0].getAll().size();
            int expected = 2; // `self` and `x`

            assertEquals(expected, actual, "Expected Eval env to have 2 items");
        });
        sub("propagates the Call block to CallContext#Eval", () -> {
            Environment contextEnv = Objects.newEnvironment();
            contextEnv.set("self", self(integer(42), "context self"));

            Environment[] evalEnv = new Environment[1];
            CallContext_ context = ctx(null, contextEnv, (node, env) -> {
                evalEnv[0] = env;
                return null;
            });

            Function function = new Function();
            function.parameters = params();

            Proc passed = new Proc();
            passed.argumentCountMandatory = true;
            mustCall(() -> function.call(context, passed));

            Proc expected = new Proc();
            expected.argumentCountMandatory = true;
            RubyObject envSelf = evalEnv[0].get("self").orElse(null);
            Proc actual = assertInstanceOf(Self.class, envSelf).block;
            assertTrue(deepEqual(expected, actual), "Expected block to equal expected");
        });
        sub("validates that the arguments match the function parameters", () -> {
            CallContext_ context = ctx(null, Objects.newMainEnvironment(), (n, e) -> null);

            Function function = new Function();
            function.parameters = params();

            sub("without block argument", () -> {
                ArgumentError expected = Objects.newWrongNumberOfArgumentsError(0, 1);

                Result<RubyObject> r = call(() -> function.call(context, str("foo")));

                assertTrue(deepEqual(expected, r.err()), "Expected error to equal expected");
            });

            sub("with block argument", () -> {
                Result<RubyObject> r = call(() -> function.call(context, new Proc()));

                assertNull(r.err(), "Expected no error");
            });

            sub("with default arguments", () -> {
                function.parameters = params(param("x", Objects.TRUE), param("y", null));

                Result<RubyObject> r = call(() -> function.call(context, integer(8)));

                assertNull(r.err(), "Expected no error");
            });
        });
    }

    static IntegerLiteral intLit(long v) {
        IntegerLiteral l = new IntegerLiteral();
        l.value = v;
        return l;
    }

    // ------------------------------------------------------------------
    // hash_test.go
    // ------------------------------------------------------------------

    // go: object.TestHashSet
    @org.junit.jupiter.api.Order(35)
    @Test
    void testHashSet() throws Exception {
        sub("Set on initialized hash", () -> {
            Hash hash = new Hash();
            hash.hashMap = new LinkedHashMap<>();
            String_ key = str("foo");
            Integer_ value = integer(42);

            RubyObject result = hash.set(key, value);

            assertEquals(1, hash.hashMap.size(), "Expected hashMap to contain 1 item");

            List<HashPair> values = new ArrayList<>(hash.hashMap.values());

            assertTrue(deepEqual(values.get(0).key(), key), "Expect hashPair Key to equal key");

            assertTrue(deepEqual(values.get(0).value(), value), "Expect hashPair Value to equal value");

            assertTrue(deepEqual(result, value), "Expect returned value to equal value");
        });
        sub("Set on uninitialized hash", () -> {
            Hash hash = new Hash();
            String_ key = str("foo");
            Integer_ value = integer(42);

            RubyObject result = hash.set(key, value);

            assertEquals(1, hash.hashMap.size(), "Expected hashMap to contain 1 item");

            List<HashPair> values = new ArrayList<>(hash.hashMap.values());

            assertTrue(deepEqual(values.get(0).key(), key), "Expect hashPair Key to equal key");

            assertTrue(deepEqual(values.get(0).value(), value), "Expect hashPair Value to equal value");

            assertTrue(deepEqual(result, value), "Expect returned value to equal value");
        });
    }

    // go: object.TestHashGet
    @org.junit.jupiter.api.Order(36)
    @Test
    void testHashGet() throws Exception {
        sub("value found", () -> {
            String_ key = str("foo");
            Integer_ value = integer(42);
            Hash hash = new Hash();
            hash.hashMap = new LinkedHashMap<>();
            hash.hashMap.put(key.hashKey(), new HashPair(key, value));

            Optional<RubyObject> result = hash.get(key);

            assertTrue(result.isPresent(), "Expected returned bool to be true, got false");

            assertTrue(deepEqual(result.get(), value), "Expect returned value to equal value");
        });
        sub("value not found", () -> {
            String_ key = str("foo");
            Hash hash = new Hash();
            hash.hashMap = new LinkedHashMap<>();

            Optional<RubyObject> result = hash.get(key);

            assertFalse(result.isPresent(), "Expected returned bool to be false, got true");

            // Go also checks `result != nil`: an absent Optional is the nil result
            assertNull(result.orElse(null), "Expect returned value to be nil");
        });
        sub("on uninitalized hash", () -> {
            String_ key = str("foo");
            Hash hash = new Hash();

            Optional<RubyObject> result = hash.get(key);

            assertFalse(result.isPresent(), "Expected returned bool to be false, got true");

            assertNull(result.orElse(null), "Expect returned value to be nil");
        });
    }

    // go: object.TestHashMap
    @org.junit.jupiter.api.Order(37)
    @Test
    void testHashMap() throws Exception {
        sub("on initialized hash", () -> {
            String_ key = str("foo");
            Integer_ value = integer(42);
            Hash hash = new Hash();
            hash.hashMap = new LinkedHashMap<>();
            hash.hashMap.put(key.hashKey(), new HashPair(key, value));

            Map<RubyObject, RubyObject> result = hash.map();

            Map<String, RubyObject> expected = new LinkedHashMap<>();
            expected.put("foo", value);

            Map<String, RubyObject> actual = new LinkedHashMap<>();
            for (Map.Entry<RubyObject, RubyObject> e : result.entrySet()) {
                actual.put(e.getKey().inspect(), e.getValue());
            }

            assertTrue(deepEqual(expected, actual), "Expected hash to equal expected");
        });
        sub("on uninitialized hash", () -> {
            Hash hash = new Hash();

            Map<RubyObject, RubyObject> result = hash.map();

            Map<String, RubyObject> expected = new LinkedHashMap<>();

            Map<String, RubyObject> actual = new LinkedHashMap<>();
            for (Map.Entry<RubyObject, RubyObject> e : result.entrySet()) {
                actual.put(e.getKey().inspect(), e.getValue());
            }

            assertTrue(deepEqual(expected, actual), "Expected hash to equal expected");
        });
    }

    // go: object.Test_hash
    @org.junit.jupiter.api.Order(38)
    @Test
    void testHash() throws Exception {
        sub("hashable object", () -> {
            String_ obj = str("bar");

            HashKey hashKey = Objects.hash(obj);

            assertEquals(obj.hashKey(), hashKey, "Expected to get the same hashKey as from the hashKey fn");
        });
        sub("object which is not hashable", () -> {
            BasicObject obj = new BasicObject();

            HashKey key = Objects.hash(obj);

            Type expectedKeyType = obj.type();

            assertEquals(expectedKeyType, key.type(), "Expected to get the same hashKey Type as the object Type");

            BasicObject obj2 = new BasicObject();

            HashKey key2 = Objects.hash(obj2);

            assertNotEquals(key, key2, "Expected different keys for different object instances");
        });
    }

    // ------------------------------------------------------------------
    // integer_test.go
    // ------------------------------------------------------------------

    // go: object.TestInteger_hashKey
    @org.junit.jupiter.api.Order(39)
    @Test
    void testIntegerHashKey() {
        Integer_ hello1 = integer(1);
        Integer_ hello2 = integer(1);
        Integer_ diff1 = integer(3);
        Integer_ diff2 = integer(3);

        assertEquals(hello2.hashKey(), hello1.hashKey(), "strings with same content have different hash keys");

        assertEquals(diff2.hashKey(), diff1.hashKey(), "strings with same content have different hash keys");

        assertNotEquals(diff1.hashKey(), hello1.hashKey(), "strings with different content have same hash keys");
    }

    // go: object.TestIntegerDiv
    @org.junit.jupiter.api.Order(40)
    @Test
    void testIntegerDiv() {
        runOpCases(
                Objects::integerDiv,
                () -> Objects.newInteger(4),
                opCase(args(Objects.newInteger(2)), Objects.newInteger(2), null),
                opCase(args(str("")), null, Objects.newCoercionTypeError(new String_(), new Integer_())),
                opCase(args(Objects.newInteger(0)), null, Objects.newZeroDivisionError()));
    }

    // go: object.TestIntegerMul
    @org.junit.jupiter.api.Order(41)
    @Test
    void testIntegerMul() {
        runOpCases(
                Objects::integerMul,
                () -> Objects.newInteger(4),
                opCase(args(Objects.newInteger(2)), Objects.newInteger(8), null),
                opCase(args(str("")), null, Objects.newCoercionTypeError(new String_(), new Integer_())));
    }

    // go: object.TestIntegerAdd
    @org.junit.jupiter.api.Order(42)
    @Test
    void testIntegerAdd() {
        runOpCases(
                Objects::integerAdd,
                () -> Objects.newInteger(2),
                opCase(args(Objects.newInteger(2)), Objects.newInteger(4), null),
                opCase(args(str("")), null, Objects.newCoercionTypeError(new String_(), new Integer_())));
    }

    // go: object.TestIntegerSub
    @org.junit.jupiter.api.Order(43)
    @Test
    void testIntegerSub() {
        runOpCases(
                Objects::integerSub,
                () -> Objects.newInteger(4),
                opCase(args(Objects.newInteger(3)), Objects.newInteger(1), null),
                opCase(args(str("")), null, Objects.newCoercionTypeError(new String_(), new Integer_())));
    }

    // go: object.TestIntegerModulo
    @org.junit.jupiter.api.Order(44)
    @Test
    void testIntegerModulo() {
        runOpCases(
                Objects::integerModulo,
                () -> Objects.newInteger(4),
                opCase(args(Objects.newInteger(3)), Objects.newInteger(1), null),
                opCase(args(str("")), null, Objects.newCoercionTypeError(new String_(), new Integer_())));
    }

    // go: object.TestIntegerLt
    @org.junit.jupiter.api.Order(45)
    @Test
    void testIntegerLt() {
        runOpCases(
                Objects::integerLt,
                () -> Objects.newInteger(4),
                opCase(args(Objects.newInteger(6)), Objects.TRUE, null),
                opCase(args(Objects.newInteger(2)), Objects.FALSE, null),
                opCase(
                        args(str("")),
                        null,
                        Objects.newArgumentError("comparison of Integer with String failed")));
    }

    // go: object.TestIntegerGt
    @org.junit.jupiter.api.Order(46)
    @Test
    void testIntegerGt() {
        runOpCases(
                Objects::integerGt,
                () -> Objects.newInteger(4),
                opCase(args(Objects.newInteger(6)), Objects.FALSE, null),
                opCase(args(Objects.newInteger(2)), Objects.TRUE, null),
                opCase(
                        args(str("")),
                        null,
                        Objects.newArgumentError("comparison of Integer with String failed")));
    }

    // go: object.TestIntegerEq
    @org.junit.jupiter.api.Order(47)
    @Test
    void testIntegerEq() {
        runOpCases(
                Objects::integerEq,
                () -> Objects.newInteger(4),
                opCase(args(Objects.newInteger(6)), Objects.FALSE, null),
                opCase(args(Objects.newInteger(4)), Objects.TRUE, null),
                opCase(
                        args(str("")),
                        null,
                        Objects.newArgumentError("comparison of Integer with String failed")));
    }

    // go: object.TestIntegerNeq
    @org.junit.jupiter.api.Order(48)
    @Test
    void testIntegerNeq() {
        runOpCases(
                Objects::integerNeq,
                () -> Objects.newInteger(4),
                opCase(args(Objects.newInteger(6)), Objects.TRUE, null),
                opCase(args(Objects.newInteger(4)), Objects.FALSE, null),
                opCase(
                        args(str("")),
                        null,
                        Objects.newArgumentError("comparison of Integer with String failed")));
    }

    // go: object.TestIntegerGte
    @org.junit.jupiter.api.Order(49)
    @Test
    void testIntegerGte() {
        runOpCases(
                Objects::integerGte,
                () -> Objects.newInteger(4),
                opCase(args(Objects.newInteger(6)), Objects.FALSE, null),
                opCase(args(Objects.newInteger(4)), Objects.TRUE, null),
                opCase(args(Objects.newInteger(2)), Objects.TRUE, null),
                opCase(
                        args(str("")),
                        null,
                        Objects.newArgumentError("comparison of Integer with String failed")));
    }

    // go: object.TestIntegerLte
    @org.junit.jupiter.api.Order(50)
    @Test
    void testIntegerLte() {
        runOpCases(
                Objects::integerLte,
                () -> Objects.newInteger(4),
                opCase(args(Objects.newInteger(6)), Objects.TRUE, null),
                opCase(args(Objects.newInteger(4)), Objects.TRUE, null),
                opCase(args(Objects.newInteger(2)), Objects.FALSE, null),
                opCase(
                        args(str("")),
                        null,
                        Objects.newArgumentError("comparison of Integer with String failed")));
    }

    // go: object.TestIntegerSpaceship
    @org.junit.jupiter.api.Order(51)
    @Test
    void testIntegerSpaceship() {
        runOpCases(
                Objects::integerSpaceship,
                () -> Objects.newInteger(4),
                opCase(args(Objects.newInteger(6)), integer(-1), null),
                opCase(args(Objects.newInteger(4)), integer(0), null),
                opCase(args(Objects.newInteger(2)), integer(1), null),
                opCase(args(str("")), Objects.NIL, null));
    }

    // ------------------------------------------------------------------
    // introspect_test.go
    // ------------------------------------------------------------------

    static Stream<Arguments> getMethodsCases() {
        return Stream.of(
                Arguments.of("no superclass public methods add super methods", false,
                        MethodVisibility.PUBLIC_METHOD, true, List.of(":foo", ":bar")),
                Arguments.of("no superclass public methods add no super methods", false,
                        MethodVisibility.PUBLIC_METHOD, false, List.of(":foo", ":bar")),
                Arguments.of("no superclass protected methods add super methods", false,
                        MethodVisibility.PROTECTED_METHOD, true, List.of(":protected_foo")),
                Arguments.of("no superclass protected methods add no super methods", false,
                        MethodVisibility.PROTECTED_METHOD, false, List.of(":protected_foo")),
                Arguments.of("no superclass private methods add super methods", false,
                        MethodVisibility.PRIVATE_METHOD, true, List.of(":private_foo")),
                Arguments.of("no superclass private methods add no super methods", false,
                        MethodVisibility.PRIVATE_METHOD, false, List.of(":private_foo")),
                Arguments.of("with superclass public methods add super methods", true,
                        MethodVisibility.PUBLIC_METHOD, true, List.of(":foo", ":bar", ":super_foo", ":super_bar")),
                Arguments.of("with superclass public methods add with super methods", true,
                        MethodVisibility.PUBLIC_METHOD, false, List.of(":foo", ":bar")),
                Arguments.of("with superclass protected methods add super methods", true,
                        MethodVisibility.PROTECTED_METHOD, true, List.of(":protected_foo", ":protected_super_foo")),
                Arguments.of("with superclass protected methods add with super methods", true,
                        MethodVisibility.PROTECTED_METHOD, false, List.of(":protected_foo")),
                Arguments.of("with superclass private methods add super methods", true,
                        MethodVisibility.PRIVATE_METHOD, true, List.of(":private_foo", ":private_super_foo")),
                Arguments.of("with superclass private methods add with super methods", true,
                        MethodVisibility.PRIVATE_METHOD, false, List.of(":private_foo")));
    }

    // go: object.TestGetMethods
    @org.junit.jupiter.api.Order(52)
    @ParameterizedTest(name = "{0}")
    @MethodSource("getMethodsCases")
    void testGetMethods(
            String name,
            boolean withSuperclass,
            MethodVisibility visibility,
            boolean addSuperclassMethods,
            List<String> expectedMethods) {
        Map<String, RubyMethod> superClassMethods = methodMap(
                "super_foo", Objects.publicMethod(null),
                "super_bar", Objects.publicMethod(null),
                "protected_super_foo", Objects.protectedMethod(null),
                "private_super_foo", Objects.privateMethod(null));
        Map<String, RubyMethod> contextMethods = methodMap(
                "foo", Objects.publicMethod(null),
                "bar", Objects.publicMethod(null),
                "protected_foo", Objects.protectedMethod(null),
                "private_foo", Objects.privateMethod(null));
        Class_ classWithoutSuperclass = classOf("", Objects.newMethodSet(contextMethods), null);
        Class_ classWithSuperclass = classOf(
                "",
                Objects.newMethodSet(contextMethods),
                classOf("", Objects.newMethodSet(superClassMethods), null));
        RubyClass class_ = withSuperclass ? classWithSuperclass : classWithoutSuperclass;

        Array result = Objects.getMethods(class_, visibility, addSuperclassMethods);

        checkMethodNames(result, expectedMethods.toArray(new String[0]));
    }

    // ------------------------------------------------------------------
    // kernel_test.go
    // ------------------------------------------------------------------

    // go: object.TestKernelMethods
    @org.junit.jupiter.api.Order(53)
    @Test
    void testKernelMethods() throws Exception {
        Map<String, RubyMethod> superClassMethods = methodMap(
                "super_foo", Objects.publicMethod(null),
                "super_bar", Objects.publicMethod(null),
                "protected_super_foo", Objects.protectedMethod(null),
                "private_super_foo", Objects.privateMethod(null));
        Map<String, RubyMethod> contextMethods = methodMap(
                "foo", Objects.publicMethod(null),
                "bar", Objects.publicMethod(null),
                "protected_foo", Objects.protectedMethod(null),
                "private_foo", Objects.privateMethod(null));

        sub("without superclass", () -> {
            CallContext_ context = ctx(testObj(classOf("", Objects.newMethodSet(contextMethods), null)));

            Result<RubyObject> r = call(() -> Objects.kernelPublicMethods(context));

            checkError(r.err(), null);

            Array array = assertInstanceOf(Array.class, r.value(), "Expected array");

            checkMethodNames(array, ":foo", ":bar");
        });
        sub("with superclass", () -> {
            CallContext_ context = ctx(testObj(classOf(
                    "",
                    Objects.newMethodSet(contextMethods),
                    classOf("", Objects.newMethodSet(superClassMethods), null))));

            Result<RubyObject> r = call(() -> Objects.kernelMethods(context));

            checkError(r.err(), null);

            Array array = assertInstanceOf(Array.class, r.value(), "Expected array");

            checkMethodNames(
                    array, ":foo", ":bar", ":super_foo", ":super_bar", ":protected_foo", ":protected_super_foo");
        });
        sub("with superclass but show singleton methods", () -> {
            Class_ klass = classOf(
                    "",
                    Objects.newMethodSet(contextMethods),
                    classOf("", Objects.newMethodSet(superClassMethods), null));
            ExtendedObject receiver = new ExtendedObject();
            receiver.rubyObject = testObj(klass);
            receiver.class_ = Objects.newEigenclass(
                    klass,
                    methodMap(
                            "public_singleton_method", Objects.publicMethod(null),
                            "protected_singleton_method", Objects.protectedMethod(null),
                            "private_singleton_method", Objects.privateMethod(null)));
            CallContext_ context = ctx(receiver);

            Result<RubyObject> r = call(() -> Objects.kernelMethods(context, Objects.FALSE));

            checkError(r.err(), null);

            Array array = assertInstanceOf(Array.class, r.value(), "Expected array");

            checkMethodNames(array, ":public_singleton_method", ":protected_singleton_method");
        });
        sub("with superclass and show regular methods", () -> {
            CallContext_ context = ctx(testObj(classOf(
                    "",
                    Objects.newMethodSet(contextMethods),
                    classOf("", Objects.newMethodSet(superClassMethods), null))));

            Result<RubyObject> r = call(() -> Objects.kernelMethods(context, Objects.TRUE));

            checkError(r.err(), null);

            Array array = assertInstanceOf(Array.class, r.value(), "Expected array");

            checkMethodNames(
                    array, ":foo", ":bar", ":protected_foo", ":super_foo", ":super_bar", ":protected_super_foo");
        });
    }

    // go: object.TestKernelIsNil
    @org.junit.jupiter.api.Order(54)
    @Test
    void testKernelIsNil() {
        CallContext_ context = ctx(Objects.TRUE);

        Result<RubyObject> r = call(() -> Objects.kernelIsNil(context));

        checkError(r.err(), null);

        Boolean_ bool = assertInstanceOf(Boolean_.class, r.value(), "Expected Boolean");

        assertEquals(false, bool.value, "Expected false, got true");
    }

    // go: object.TestKernelClass
    @org.junit.jupiter.api.Order(55)
    @Test
    void testKernelClass() throws Exception {
        sub("regular object", () -> {
            CallContext_ context = ctx(integer(1));

            Result<RubyObject> r = call(() -> Objects.kernelClass(context));

            checkError(r.err(), null);

            Class_ cl = assertInstanceOf(Class_.class, r.value(), "Expected Class");

            RubyClassObject expected = Objects.integerClass;
            assertTrue(deepEqual(expected, cl), "Expected class to equal integerClass");
        });
        sub("class object", () -> {
            CallContext_ context = ctx(Objects.stringClass);

            Result<RubyObject> r = call(() -> Objects.kernelClass(context));

            checkError(r.err(), null);

            RubyClassObject expected = Objects.classClass;
            assertTrue(deepEqual(expected, r.value()), "Expected class to equal classClass");
        });
        sub("class class", () -> {
            CallContext_ context = ctx(Objects.classClass);

            Result<RubyObject> r = call(() -> Objects.kernelClass(context));

            checkError(r.err(), null);

            RubyClassObject expected = Objects.classClass;
            assertTrue(deepEqual(expected, r.value()), "Expected class to equal classClass");
        });
    }

    /** The require tests' `$LOADED_FEATURES` check: the env global is an Array equal to expected. */
    static void checkLoadedFeatures(Environment env, Array expected) {
        Optional<RubyObject> loadedFeatures = env.get("$LOADED_FEATURES");
        assertTrue(loadedFeatures.isPresent(), "Expected env to contain global $LOADED_FEATURES");

        Array arr = assertInstanceOf(Array.class, loadedFeatures.get(), "Expected $LOADED_FEATURES to be an Array");

        assertTrue(deepEqual(expected, arr), "Expected $LOADED_FEATURES to equal " + expected.inspect());
    }

    /** Eval of the Go "env side effects constants" test (module/class/assignment handling). */
    static RubyObject requireConstantsEval(Node node, Environment env) {
        if (node instanceof Program program) {
            RubyObject result = null;
            for (Statement statement : program.statements) {
                result = requireConstantsEval(statement, env);
            }
            return result;
        } else if (node instanceof ModuleExpression moduleExpr) {
            Optional<RubyObject> found = env.get(moduleExpr.name.value);
            RubyObject module = found.isPresent() ? found.get() : Objects.newModule(moduleExpr.name.value, env);
            Environment moduleEnv = (Environment) module;
            moduleEnv.set("self", self(module, moduleExpr.name.value));
            RubyObject selfObject = moduleEnv.get("self").orElse(null);
            Self self = (Self) selfObject;
            env.set(moduleExpr.name.value, self.rubyObject);
            return module;
        } else if (node instanceof ClassExpression classExpr) {
            String superClassName = "Object";
            if (classExpr.superClass != null) {
                superClassName = classExpr.superClass.value;
            }
            Optional<RubyObject> superClass = env.get(superClassName);
            if (superClass.isEmpty()) {
                throw new IllegalStateException(
                        "eval class superclass", Objects.newUninitializedConstantNameError(superClassName));
            }
            Optional<RubyObject> found = env.get(classExpr.name.value);
            RubyObject class_ = found.isPresent()
                    ? found.get()
                    : Objects.newClass(classExpr.name.value, (RubyClassObject) superClass.get(), env);
            Environment classEnv = (Environment) class_;
            classEnv.set("self", self(class_, classExpr.name.value));
            RubyObject selfObject = classEnv.get("self").orElse(null);
            Self self = (Self) selfObject;
            env.set(classExpr.name.value, self.rubyObject);
            return class_;
        } else if (node instanceof ExpressionStatement exprStatement) {
            return requireConstantsEval(exprStatement.expression, env);
        } else if (node instanceof Assignment assignment) {
            RubyObject val = requireConstantsEval(assignment.right, env);
            env.set(assignment.toString(), val);
            return val;
        }
        return Objects.TRUE;
    }

    /** Eval of the Go "env side effects local variables" test (assignment handling only). */
    static RubyObject requireLocalVariablesEval(Node node, Environment env) {
        if (node instanceof Program program) {
            RubyObject result = null;
            for (Statement statement : program.statements) {
                result = requireLocalVariablesEval(statement, env);
            }
            return result;
        } else if (node instanceof ExpressionStatement exprStatement) {
            return requireLocalVariablesEval(exprStatement.expression, env);
        } else if (node instanceof Assignment assignment) {
            RubyObject val = requireLocalVariablesEval(assignment.right, env);
            env.set(assignment.toString(), val);
            return val;
        }
        return Objects.TRUE;
    }

    // go: object.TestKernelRequire
    @org.junit.jupiter.api.Order(56)
    @Test
    void testKernelRequire() throws Exception {
        ensureFixtures();
        sub("wiring together", () -> {
            int[] evalCallCount = {0};
            Node[] evalCallASTNode = new Node[1];
            BiFunction<Node, Environment, RubyObject> eval = (node, env) -> {
                evalCallCount[0]++;
                evalCallASTNode[0] = node;
                return Objects.TRUE;
            };
            CallContext_ context = ctx(new Object_(), Objects.newEnvironment(), eval);
            String_ name = str("./fixtures/testfile.rb");

            Result<RubyObject> r = call(() -> Objects.kernelRequire(context, name));
            assertNull(r.err(), "expected no error");

            Boolean_ boolean_ = assertInstanceOf(Boolean_.class, r.value(), "Expected Boolean");

            assertSame(Objects.TRUE, boolean_, "Expected return to equal TRUE, got FALSE");

            assertEquals(1, evalCallCount[0], "Expected context.Eval to be called once");

            String expectedASTNodeString = "x = 5";
            String actualASTNodeString = evalCallASTNode[0].toString();
            assertEquals(expectedASTNodeString, actualASTNodeString, "Expected Eval AST param to equal \"x = 5\"");
        });
        sub("env side effects no $LOADED_FEATURES", () -> {
            Environment env = Objects.newEnvironment();
            BiFunction<Node, Environment, RubyObject> eval = (node, e) -> Objects.TRUE;
            CallContext_ context = ctx(new Object_(), env, eval);
            String_ name = str("./fixtures/testfile.rb");

            mustCall(() -> Objects.kernelRequire(context, name));

            checkLoadedFeatures(env, Objects.newArray(str(abs("./fixtures/testfile.rb"))));
        });
        sub("env side effects missing suffix", () -> {
            Environment env = Objects.newEnvironment();
            BiFunction<Node, Environment, RubyObject> eval = (node, e) -> Objects.TRUE;
            CallContext_ context = ctx(new Object_(), env, eval);
            String_ name = str("./fixtures/testfile");

            mustCall(() -> Objects.kernelRequire(context, name));

            checkLoadedFeatures(env, Objects.newArray(str(abs("./fixtures/testfile.rb"))));
        });
        sub("env side effects $LOADED_FEATURES exist", () -> {
            Environment env = Objects.newEnvironment();
            env.setGlobal("$LOADED_FEATURES", Objects.newArray(str("foo")));
            BiFunction<Node, Environment, RubyObject> eval = (node, e) -> Objects.TRUE;
            CallContext_ context = ctx(new Object_(), env, eval);
            String_ name = str("./fixtures/testfile");

            mustCall(() -> Objects.kernelRequire(context, name));

            checkLoadedFeatures(env, Objects.newArray(str("foo"), str(abs("./fixtures/testfile.rb"))));
        });
        sub("env side effects constants", () -> {
            Environment env = Objects.newMainEnvironment();
            // Go: a bit messy and error prone to duplicate the code from evaluator.
            BiFunction<Node, Environment, RubyObject> eval = ObjectTest::requireConstantsEval;
            CallContext_ context = ctx(new Object_(), env, eval);
            String_ name = str("./fixtures/testfile_constants.rb");

            mustCall(() -> Objects.kernelRequire(context, name));

            Optional<RubyObject> module = env.get("A");
            assertTrue(module.isPresent(), "Expected env to contain object for 'A'");
            assertInstanceOf(Module_.class, module.orElse(null), "Expected env value 'A' to be a Module");

            Optional<RubyObject> cl = env.get("B");
            assertTrue(cl.isPresent(), "Expected env to contain object for 'B'");
            assertInstanceOf(Class_.class, cl.orElse(null), "Expected env value 'B' to be a class");
        });
        sub("env side effects local variables", () -> {
            Environment env = Objects.newEnvironment();
            BiFunction<Node, Environment, RubyObject> eval = ObjectTest::requireLocalVariablesEval;
            CallContext_ context = ctx(new Object_(), env, eval);
            String_ name = str("./fixtures/testfile");

            mustCall(() -> Objects.kernelRequire(context, name));

            assertFalse(env.get("x").isPresent(), "Expected local variable not to leak over require");
        });
        sub("file does not exist", () -> {
            Environment env = Objects.newEnvironment();
            env.setGlobal("$:", Objects.newArray());
            BiFunction<Node, Environment, RubyObject> eval = (node, e) -> Objects.TRUE;
            CallContext_ context = ctx(new Object_(), env, eval);
            String_ name = str("file/not/exist");

            Result<RubyObject> r = call(() -> Objects.kernelRequire(context, name));
            assertTrue(r.err() != null, "Expected error not to be nil");

            LoadError expectedErr = Objects.newNoSuchFileLoadError("file/not/exist");
            assertTrue(deepEqual(expectedErr, r.err()), "Expected error to equal expectedErr");

            checkLoadedFeatures(env, Objects.newArray());
        });
        sub("syntax error", () -> {
            Environment env = Objects.newEnvironment();
            BiFunction<Node, Environment, RubyObject> eval = (node, e) -> Objects.TRUE;
            CallContext_ context = ctx(new Object_(), env, eval);
            String_ name = str("./fixtures/testfile_syntax_error.rb");

            Result<RubyObject> r = call(() -> Objects.kernelRequire(context, name));
            assertTrue(r.err() != null, "Expected error not to be nil");

            SyntaxError syntaxErr = assertInstanceOf(SyntaxError.class, r.err(), "Expected syntax error");

            Throwable underlyingErr = syntaxErr.underlyingError();
            assertTrue(Parsers.isEOFError(underlyingErr), "Expected EOF error");

            checkLoadedFeatures(env, Objects.newArray());
        });
        sub("thrown error", () -> {
            Environment env = Objects.newEnvironment();
            BiFunction<Node, Environment, RubyObject> eval = (node, e) -> {
                throw Objects.newException("something went wrong");
            };
            CallContext_ context = ctx(new Object_(), env, eval);
            String_ name = str("./fixtures/testfile_name_error.rb");

            Result<RubyObject> r = call(() -> Objects.kernelRequire(context, name));
            assertTrue(r.err() != null, "Expected error not to be nil");

            Exception_ expectedErr = Objects.newException("something went wrong");
            assertTrue(deepEqual(expectedErr, cause(r.err())), "Expected error to equal expectedErr");

            checkLoadedFeatures(env, Objects.newArray());
        });
        sub("already loaded", () -> {
            String abs = abs("./fixtures/testfile.rb");
            Environment env = Objects.newEnvironment();
            env.setGlobal("$LOADED_FEATURES", Objects.newArray(str(abs)));
            BiFunction<Node, Environment, RubyObject> eval = (node, e) -> Objects.TRUE;
            CallContext_ context = ctx(new Object_(), env, eval);
            String_ name = str("./fixtures/testfile.rb");

            Result<RubyObject> r = call(() -> Objects.kernelRequire(context, name));
            assertNull(r.err(), "Expected no error");

            Boolean_ boolean_ = assertInstanceOf(Boolean_.class, r.value(), "Expected Boolean");

            assertSame(Objects.FALSE, boolean_, "Expected return to equal FALSE, got TRUE");

            checkLoadedFeatures(env, Objects.newArray(str(abs)));
        });
    }

    // go: object.TestKernelExtend
    @org.junit.jupiter.api.Order(57)
    @Test
    void testKernelExtend() {
        Object_ objectToExtend = new Object_();
        Environment env = Objects.newEnvironment();
        env.set("foo", objectToExtend);
        CallContext_ context = ctx(objectToExtend, env);

        Module_ module = Objects.newModule("Ext", methodMap("foo", Objects.publicMethod(null)), null);

        Result<RubyObject> r = call(() -> Objects.kernelExtend(context, module));

        checkError(r.err(), null);

        ExtendedObject extended =
                assertInstanceOf(ExtendedObject.class, r.value(), "Expected result to be an extendedObject");

        assertTrue(
                deepEqual(objectToExtend, extended.rubyObject), "Expected result to equal objectToExtend");

        MethodSet_ expectedMethods = new MethodSet_();
        expectedMethods.methods = new LinkedHashMap<>();
        Mixin expectedMixin = new Mixin();
        expectedMixin.rubyClassObject = (RubyClassObject) objectToExtend.class_();
        expectedMixin.modules = new ArrayList<>(List.of(module));
        Eigenclass expectedClass = new Eigenclass();
        expectedClass.methods = expectedMethods;
        expectedClass.wrappedClass = expectedMixin;
        expectedClass.environment = Objects.newEnvironment();
        assertTrue(
                deepEqual(expectedClass, extended.class_()), "Expected wrapped class to equal expectedClass");

        Optional<RubyObject> actual = env.get("foo");
        assertTrue(actual.isPresent(), "Not found in env");
        assertTrue(deepEqual(extended, actual.get()), "Expected context receiver to equal extended");
    }

    // go: object.TestKernelBlockGiven
    @org.junit.jupiter.api.Order(58)
    @Test
    void testKernelBlockGiven() throws Exception {
        sub("block present", () -> {
            Object_ object = new Object_();
            Environment env = Objects.newEnvironment();
            Proc block = new Proc();
            Self receiver = self(object, "foo");
            receiver.block = block;
            CallContext_ context = ctx(receiver, env);

            Result<RubyObject> r = call(() -> Objects.kernelBlockGiven(context));

            checkError(r.err(), null);

            checkResult(r.value(), Objects.TRUE);
        });
        sub("no block present", () -> {
            Object_ object = new Object_();
            Environment env = Objects.newEnvironment();
            CallContext_ context = ctx(self(object, "foo"), env);

            Result<RubyObject> r = call(() -> Objects.kernelBlockGiven(context));

            checkError(r.err(), null);

            checkResult(r.value(), Objects.FALSE);
        });
    }

    static Proc tapBlock(List<goruby.ast.FunctionParameter> parameters) {
        Proc block = new Proc();
        block.parameters = parameters;
        block.body = block();
        block.env = Objects.newEnvironment();
        return block;
    }

    // go: object.TestKernelTap
    @org.junit.jupiter.api.Order(59)
    @Test
    void testKernelTap() throws Exception {
        sub("with block", () -> {
            Object_ object = new Object_();
            Environment env = Objects.newEnvironment();
            BiFunction<Node, Environment, RubyObject> eval = (node, e) -> Objects.TRUE;
            CallContext_ context = ctx(object, env, eval);
            Proc block = tapBlock(new ArrayList<>(List.of(astParam("o"))));

            Result<RubyObject> r = call(() -> Objects.kernelTap(context, block));

            checkError(r.err(), null);

            checkResult(r.value(), object);
        });
        sub("with args and block", () -> {
            Object_ object = new Object_();
            Environment env = Objects.newEnvironment();
            BiFunction<Node, Environment, RubyObject> eval = (node, e) -> Objects.TRUE;
            CallContext_ context = ctx(object, env, eval);
            Proc block = tapBlock(new ArrayList<>(List.of(astParam("o"))));

            Result<RubyObject> r = call(() -> Objects.kernelTap(context, Objects.NIL, block));

            ArgumentError expected = Objects.newWrongNumberOfArgumentsError(0, 1);
            checkError(r.err(), expected);
        });
        sub("without block", () -> {
            Object_ object = new Object_();
            Environment env = Objects.newEnvironment();
            BiFunction<Node, Environment, RubyObject> eval = (node, e) -> Objects.TRUE;
            CallContext_ context = ctx(object, env, eval);

            Result<RubyObject> r = call(() -> Objects.kernelTap(context));

            LocalJumpError expectedError = Objects.newNoBlockGivenLocalJumpError();
            checkError(r.err(), expectedError);
        });
        sub("with block error", () -> {
            Object_ object = new Object_();
            Environment env = Objects.newEnvironment();
            BiFunction<Node, Environment, RubyObject> eval = (node, e) -> {
                throw Objects.newException("An error");
            };
            CallContext_ context = ctx(object, env, eval);
            Proc block = tapBlock(new ArrayList<>());

            Result<RubyObject> r = call(() -> Objects.kernelTap(context, block));

            Exception_ expected = Objects.newException("An error");
            checkError(r.err(), expected);
        });
    }

    // go: object.TestKernelToS
    @org.junit.jupiter.api.Order(60)
    @Test
    void testKernelToS() throws Exception {
        sub("object as receiver", () -> {
            CallContext_ context = ctx(new Module_());

            Result<RubyObject> r = call(() -> Objects.kernelToS(context));

            checkError(r.err(), null);

            String_ expected = str("#<Module:" + ptr(context.receiver) + ">");

            checkResult(r.value(), expected);
        });
        sub("self object as receiver", () -> {
            Self self = self(new Module_(), "foo");
            CallContext_ context = ctx(self);

            Result<RubyObject> r = call(() -> Objects.kernelToS(context));

            checkError(r.err(), null);

            String_ expected = str("#<Module:" + ptr(self.rubyObject) + ">");

            checkResult(r.value(), expected);
        });
    }

    // go: object.TestKernelRaise
    @org.junit.jupiter.api.Order(61)
    @Test
    void testKernelRaise() throws Exception {
        Self object = self(new Object_(), "x");
        Environment env = Objects.newMainEnvironment();
        CallContext_ context = ctx(object, env);

        sub("without args", () -> {
            Result<RubyObject> r = call(() -> Objects.kernelRaise(context));
            checkResult(r.value(), null);
            checkError(r.err(), Objects.newRuntimeError(""));
        });
        sub("with 1 arg", () -> {
            sub("string argument", () -> {
                Result<RubyObject> r = call(() -> Objects.kernelRaise(context, str("ouch")));
                checkResult(r.value(), null);
                checkError(r.err(), Objects.newRuntimeError("ouch"));
            });
            sub("class argument", () -> {
                sub("exception class", () -> {
                    Result<RubyObject> r = call(() -> Objects.kernelRaise(context, Objects.standardErrorClass));
                    checkResult(r.value(), null);
                    checkError(r.err(), stdErr("StandardError"));
                });
                sub("other class", () -> {
                    Result<RubyObject> r = call(() -> Objects.kernelRaise(context, Objects.stringClass));
                    checkResult(r.value(), null);
                    TypeError expected = new TypeError();
                    expected.message = "exception class/object expected";
                    checkError(r.err(), expected);
                });
                sub("object with #exception returning exception", () -> {
                    Objects.MethodFn exceptionFn = (c, a) -> stdErr("err");
                    ExtendedObject obj = new ExtendedObject();
                    obj.rubyObject = new Object_();
                    obj.class_ = Objects.newEigenclass(
                            Objects.objectClass, methodMap("exception", Objects.publicMethod(exceptionFn)));
                    obj.environment = Objects.newEnvironment();
                    Result<RubyObject> r = call(() -> Objects.kernelRaise(context, obj));
                    checkResult(r.value(), null);
                    checkError(r.err(), stdErr("err"));
                });
            });
        });
    }

    // ------------------------------------------------------------------
    // method_set_test.go
    // ------------------------------------------------------------------

    // go: object.TestWithArity
    @org.junit.jupiter.api.Order(62)
    @Test
    void testWithArity() {
        RubyMethod wrappedMethod = Objects.publicMethod((c, a) -> Objects.newInteger(1));

        record Case(int arity, RubyObject[] arguments, RubyObject result, RuntimeException err) {}

        Case[] tests = {
            new Case(1, args(Objects.NIL), Objects.newInteger(1), null),
            new Case(1, args(Objects.NIL, Objects.NIL), null, Objects.newWrongNumberOfArgumentsError(1, 2)),
            new Case(2, args(Objects.NIL), null, Objects.newWrongNumberOfArgumentsError(2, 1)),
        };

        for (Case testCase : tests) {
            RubyMethod fn = Objects.withArity(testCase.arity(), wrappedMethod);
            CallContext_ context = ctx(Objects.NIL);

            Result<RubyObject> r = call(() -> fn.call(context, testCase.arguments()));

            checkResult(r.value(), testCase.result());

            checkError(r.err(), testCase.err());
        }
    }

    // ------------------------------------------------------------------
    // module_test.go
    // ------------------------------------------------------------------

    // go: object.TestModule_hashKey
    @org.junit.jupiter.api.Order(63)
    @Test
    void testModuleHashKey() {
        Module_ hello1 = new Module_();
        hello1.name = "Hello World";
        Module_ hello2 = new Module_();
        hello2.name = "Hello World";
        Module_ diff1 = new Module_();
        diff1.name = "My name is johnny";
        Module_ diff2 = new Module_();
        diff2.name = "My name is johnny";

        assertEquals(hello2.hashKey(), hello1.hashKey(), "strings with same content have different hash keys");

        assertEquals(diff2.hashKey(), diff1.hashKey(), "strings with same content have different hash keys");

        assertNotEquals(diff1.hashKey(), hello1.hashKey(), "strings with different content have same hash keys");
    }

    // go: object.TestModuleToS
    @org.junit.jupiter.api.Order(64)
    @Test
    void testModuleToS() throws Exception {
        sub("class as receiver", () -> {
            CallContext_ context = ctx(Objects.moduleClass);

            Result<RubyObject> r = call(() -> Objects.moduleToS(context));

            checkError(r.err(), null);

            String_ expected = str("Module");

            checkResult(r.value(), expected);
        });
        sub("object as receiver", () -> {
            CallContext_ context = ctx(new Module_());

            Result<RubyObject> r = call(() -> Objects.moduleToS(context));

            checkError(r.err(), null);

            String_ expected = str("#<Module:" + ptr(context.receiver) + ">");

            checkResult(r.value(), expected);
        });
        sub("self object as receiver", () -> {
            Self self = self(new Module_(), "foo");
            CallContext_ context = ctx(self);

            Result<RubyObject> r = call(() -> Objects.moduleToS(context));

            checkError(r.err(), null);

            String_ expected = str("#<Module:" + ptr(self.rubyObject) + ">");

            checkResult(r.value(), expected);
        });
        sub("self class as receiver", () -> {
            Self self = self(Objects.moduleClass, "foo");
            CallContext_ context = ctx(self);

            Result<RubyObject> r = call(() -> Objects.moduleToS(context));

            checkError(r.err(), null);

            String_ expected = str("Module");

            checkResult(r.value(), expected);
        });
    }

    // go: object.TestModuleAncestors
    @org.junit.jupiter.api.Order(65)
    @Test
    void testModuleAncestors() throws Exception {
        sub("class extending from BasicObject", () -> {
            CallContext_ context =
                    ctx(classOf("BasicObjectAsParent", null, Objects.basicObjectClass));

            Result<RubyObject> r = call(() -> Objects.moduleAncestors(context));

            checkError(r.err(), null);

            Array array = assertInstanceOf(Array.class, r.value(), "Expected result to be an Array");

            assertEquals(2, array.elements.size(), "Expected one ancestor");

            String expected = "[" + String.join(", ", "BasicObjectAsParent", "BasicObject") + "]";
            String actual = array.inspect();

            assertEquals(expected, actual, "Expected ancestors to equal expected");
        });
        sub("class with mixed in modules", () -> {
            CallContext_ context = ctx(Objects.newMixin(
                    classOf("BasicObjectAsParent", null, Objects.basicObjectClass), Objects.kernelModule));

            Result<RubyObject> r = call(() -> Objects.moduleAncestors(context));

            checkError(r.err(), null);

            Array array = assertInstanceOf(Array.class, r.value(), "Expected result to be an Array");

            int expectedAncestors = 3;
            assertEquals(expectedAncestors, array.elements.size(), "Expected 3 ancestors");

            String expected = "[" + String.join(", ", "BasicObjectAsParent", "Kernel", "BasicObject") + "]";
            String actual = array.inspect();

            assertEquals(expected, actual, "Expected ancestors to equal expected");
        });
        sub("core class hierarchies", () -> {
            record Case(RubyClassObject clazz, List<String> expectedAncestors) {}

            Case[] tests = {
                new Case(Objects.basicObjectClass, List.of("BasicObject")),
                new Case(Objects.objectClass, List.of("Object", "Kernel", "BasicObject")),
            };

            for (Case testCase : tests) {
                sub(testCase.clazz().inspect(), () -> {
                    CallContext_ context = ctx(testCase.clazz());

                    Result<RubyObject> r = call(() -> Objects.moduleAncestors(context));

                    checkError(r.err(), null);

                    Array array = assertInstanceOf(Array.class, r.value(), "Expected result to be an Array");

                    assertEquals(
                            testCase.expectedAncestors().size(),
                            array.elements.size(),
                            "Expected ancestor count to equal expected");

                    String expected = "[" + String.join(", ", testCase.expectedAncestors()) + "]";
                    String actual = array.inspect();

                    assertEquals(expected, actual, "Expected ancestors to equal expected");
                });
            }
        });
    }

    // go: object.TestModuleIncludedModules
    @org.junit.jupiter.api.Order(66)
    @Test
    void testModuleIncludedModules() {
        Class_ receiver = new Class_();
        receiver.superClass = Objects.newMixin(Objects.basicObjectClass, Objects.kernelModule);
        CallContext_ context = ctx(receiver);

        Result<RubyObject> r = call(() -> Objects.moduleIncludedModules(context));

        checkError(r.err(), null);

        Array array = assertInstanceOf(Array.class, r.value(), "Expected result to be an Array");

        List<String> expectedModules = List.of("Kernel");
        assertEquals(expectedModules.size(), array.elements.size(), "Expected 1 module(s)");

        String expected = "[" + String.join(", ", expectedModules) + "]";
        String actual = array.inspect();

        assertEquals(expected, actual, "Expected modules to equal expected");
    }

    // go: object.TestModuleInstanceMethods
    @org.junit.jupiter.api.Order(67)
    @Test
    void testModuleInstanceMethods() throws Exception {
        Map<String, RubyMethod> superClassMethods = methodMap(
                "super_foo", Objects.publicMethod(null),
                "super_bar", Objects.publicMethod(null),
                "private_super_foo", Objects.privateMethod(null));
        Map<String, RubyMethod> contextMethods = methodMap(
                "foo", Objects.publicMethod(null),
                "bar", Objects.publicMethod(null),
                "private_foo", Objects.privateMethod(null));

        sub("without superclass", () -> {
            CallContext_ context = ctx(classOf("", Objects.newMethodSet(contextMethods), null));

            Result<RubyObject> r = call(() -> Objects.modulePublicInstanceMethods(context));

            checkError(r.err(), null);

            Array array = assertInstanceOf(Array.class, r.value(), "Expected array");

            checkMethodNames(array, ":foo", ":bar");
        });
        sub("with superclass", () -> {
            CallContext_ context = ctx(classOf(
                    "",
                    Objects.newMethodSet(contextMethods),
                    classOf("", Objects.newMethodSet(superClassMethods), null)));

            Result<RubyObject> r = call(() -> Objects.modulePublicInstanceMethods(context));

            checkError(r.err(), null);

            Array array = assertInstanceOf(Array.class, r.value(), "Expected array");

            checkMethodNames(array, ":foo", ":bar", ":super_foo", ":super_bar");
        });
        sub("with superclass but boolean arg false", () -> {
            CallContext_ context = ctx(classOf(
                    "",
                    Objects.newMethodSet(contextMethods),
                    classOf("", Objects.newMethodSet(superClassMethods), null)));

            Result<RubyObject> r = call(() -> Objects.modulePublicInstanceMethods(context, Objects.FALSE));

            checkError(r.err(), null);

            Array array = assertInstanceOf(Array.class, r.value(), "Expected array");

            checkMethodNames(array, ":foo", ":bar");
        });
        sub("with superclass and boolean arg true", () -> {
            CallContext_ context = ctx(classOf(
                    "",
                    Objects.newMethodSet(contextMethods),
                    classOf("", Objects.newMethodSet(superClassMethods), null)));

            Result<RubyObject> r = call(() -> Objects.modulePublicInstanceMethods(context, Objects.TRUE));

            checkError(r.err(), null);

            Array array = assertInstanceOf(Array.class, r.value(), "Expected array");

            checkMethodNames(array, ":foo", ":bar", ":super_foo", ":super_bar");
        });
    }

    static Self appendFeaturesReceiver() {
        Class_ cl = new Class_();
        cl.superClass = Objects.objectClass;
        cl.environment = Objects.newEnvironment();
        return self(cl, "X");
    }

    // go: object.TestModuleAppendFeatures
    @org.junit.jupiter.api.Order(68)
    @Test
    void testModuleAppendFeatures() throws Exception {
        sub("argument validation", () -> {
            CallContext_ context = ctx(appendFeaturesReceiver());

            Result<RubyObject> r = call(() -> Objects.moduleAppendFeatures(context, integer(2)));

            checkError(r.err(), Objects.newWrongArgumentTypeError(new Module_(), new Integer_()));
        });
        sub("return value", () -> {
            CallContext_ context = ctx(appendFeaturesReceiver());

            Module_ module = Objects.newModule("foo", null);

            Result<RubyObject> r = call(() -> Objects.moduleAppendFeatures(context, module));

            checkError(r.err(), null);

            checkResult(r.value(), module);
        });
        sub("add constants", () -> {
            Environment outer = Objects.newEnvironment();
            outer.set("A", str("foo"));
            outer.set("C", sym("bar"));
            Environment env = Objects.newEnclosedEnvironment(outer);
            env.set("A", integer(4));
            env.set("B", integer(6));
            Module_ receiver = Objects.newModule("X", env);
            CallContext_ context = ctx(self(receiver, "X"));

            Module_ module = Objects.newModule("foo", null);

            call(() -> Objects.moduleAppendFeatures(context, module));

            Optional<RubyObject> a = module.get("A");
            assertTrue(a.isPresent(), "Expected constant A to be within module env");
            checkResult(integer(4), a.orElse(null));

            Optional<RubyObject> b = module.get("B");
            assertTrue(b.isPresent(), "Expected constant B to be within module env");
            checkResult(integer(6), b.orElse(null));

            Optional<RubyObject> c = module.get("C");
            assertTrue(c.isPresent(), "Expected constant C to be within module env");
            checkResult(sym("bar"), c.orElse(null));
        });
        sub("add instance variables", () -> {
            Environment outer = Objects.newEnvironment();
            outer.set("@foo", str("foo"));
            outer.set("@qux", sym("bar"));
            Environment env = Objects.newEnclosedEnvironment(outer);
            env.set("@foo", integer(4));
            env.set("@bar", integer(6));
            Module_ receiver = Objects.newModule("X", env);
            CallContext_ context = ctx(self(receiver, "X"));

            Module_ module = Objects.newModule("foo", null);

            call(() -> Objects.moduleAppendFeatures(context, module));

            Optional<RubyObject> a = module.get("@foo");
            assertTrue(a.isPresent(), "Expected module variable foo to be within module env");
            checkResult(integer(4), a.orElse(null));

            Optional<RubyObject> b = module.get("@bar");
            assertTrue(b.isPresent(), "Expected module variable bar to be within module env");
            checkResult(integer(6), b.orElse(null));

            Optional<RubyObject> c = module.get("@qux");
            assertTrue(c.isPresent(), "Expected module variable qux to be within module env");
            checkResult(sym("bar"), c.orElse(null));
        });
        sub("does not add local variables", () -> {
            Environment outer = Objects.newEnvironment();
            outer.set("foo", str("foo"));
            outer.set("qux", sym("bar"));
            Environment env = Objects.newEnclosedEnvironment(outer);
            env.set("foo", integer(4));
            env.set("bar", integer(6));
            Module_ receiver = Objects.newModule("X", env);
            CallContext_ context = ctx(self(receiver, "X"));

            Module_ module = Objects.newModule("foo", null);

            call(() -> Objects.moduleAppendFeatures(context, module));

            assertFalse(module.get("foo").isPresent(), "Expected local variable foo not to be within module env");

            assertFalse(module.get("bar").isPresent(), "Expected local variable bar not to be within module env");

            assertFalse(module.get("qux").isPresent(), "Expected local variable qux not to be within module env");
        });
        sub("add methods", () -> {
            Map<String, RubyMethod> methods = methodMap("a", null, "b", null, "c", null);
            Module_ receiver = Objects.newModule("X", methods, null);
            CallContext_ context = ctx(self(receiver, "X"));

            Module_ module = Objects.newModule("foo", null);

            call(() -> Objects.moduleAppendFeatures(context, module));

            MethodSet moduleMethods = module.class_.methods();
            assertTrue(moduleMethods.get("a").isPresent(), "Expected method a to be within module class");

            assertTrue(moduleMethods.get("b").isPresent(), "Expected method b to be within module class");

            assertTrue(moduleMethods.get("c").isPresent(), "Expected method c to be within module class");
        });
    }

    // go: object.TestModuleInclude
    @org.junit.jupiter.api.Order(69)
    @Test
    void testModuleInclude() throws Exception {
        sub("argument validation", () -> {
            CallContext_ context = ctx(self(Objects.newModule("X", null), "X"));

            Result<RubyObject> r = call(() -> Objects.moduleInclude(context));
            checkError(r.err(), Objects.newWrongNumberOfArgumentsError(1, 0));

            r = call(() -> Objects.moduleInclude(context, integer(2), Objects.newModule("X", null)));
            checkError(r.err(), Objects.newWrongArgumentTypeError(new Module_(), new Integer_()));

            r = call(() -> Objects.moduleInclude(context, Objects.newModule("X", null), sym("d")));
            checkError(r.err(), Objects.newWrongArgumentTypeError(new Module_(), new Symbol()));
        });
        sub("return value", () -> {
            CallContext_ context = ctx(self(Objects.newModule("X", null), "X"));

            Module_ module = Objects.newModule("foo", null);

            Result<RubyObject> r = call(() -> Objects.moduleInclude(context, module));

            checkError(r.err(), null);

            checkResult(r.value(), context.receiver);
        });
        sub("calls #append_features on each parameter in reverse order", () -> {
            Objects_ calls = new Objects_();
            RubyMethod mockMethod = Objects.withArity(1, Objects.privateMethod((ctx, a) -> {
                Module_ mod = a[0] instanceof Module_ m ? m : null;
                if (mod == null) {
                    throw Objects.newWrongArgumentTypeError(mod, a[0]);
                }
                calls.add(mod);
                return mod;
            }));
            CallContext_ context = ctx(self(
                    Objects.newModule("X", methodMap("append_features", mockMethod), null), "X"));

            Module_ module1 = Objects.newModule("foo", null);
            Module_ module2 = Objects.newModule("bar", null);
            Module_ module3 = Objects.newModule("qux", null);

            Result<RubyObject> r = call(() -> Objects.moduleInclude(context, module1, module2, module3));

            checkError(r.err(), null);

            assertEquals(3, calls.size(), "Expected #append_features to be called 3 times");

            Objects_ expected = new Objects_();
            expected.add(module3);
            expected.add(module2);
            expected.add(module1);
            assertTrue(deepEqual(expected, calls), "Expected #append_features to be called with expected");
        });
    }

    // ------------------------------------------------------------------
    // new_test.go / nil_test.go
    // ------------------------------------------------------------------

    // go: object.TestNilIsNil
    @org.junit.jupiter.api.Order(70)
    @Test
    void testNilIsNil() {
        CallContext_ context = ctx(Objects.NIL);

        Result<RubyObject> r = call(() -> Objects.nilIsNil(context));

        checkError(r.err(), null);

        Boolean_ boolean_ = assertInstanceOf(Boolean_.class, r.value(), "Expected Boolean");

        assertEquals(true, boolean_.value, "Expected true, got false");
    }

    // ------------------------------------------------------------------
    // proc_test.go
    // ------------------------------------------------------------------

    // go: object.TestExtractBlockFromArgs
    @org.junit.jupiter.api.Order(71)
    @Test
    void testExtractBlockFromArgs() throws Exception {
        sub("args empty", () -> {
            List<RubyObject> args = list();

            Objects.ExtractBlockFromArgsResult res = Objects.extractBlockFromArgs(args);

            assertFalse(res.ok(), "Expected no block found");

            assertNull(res.block(), "Expected block to be nil");

            assertEquals(0, res.args().size(), "Expected remaining args to have length 0");
        });
        sub("args with block only", () -> {
            List<RubyObject> args = list(new Proc());

            Objects.ExtractBlockFromArgsResult res = Objects.extractBlockFromArgs(args);

            assertTrue(res.ok(), "Expected block found");

            assertTrue(res.block() != null, "Expected block not to be nil");

            assertEquals(0, res.args().size(), "Expected remaining args to have length 0");
        });
        sub("args with nil and block", () -> {
            List<RubyObject> args = list(Objects.NIL, new Proc());

            Objects.ExtractBlockFromArgsResult res = Objects.extractBlockFromArgs(args);

            assertTrue(res.ok(), "Expected block found");

            assertTrue(res.block() != null, "Expected block not to be nil");

            assertEquals(1, res.args().size(), "Expected remaining args to have length 1");

            List<RubyObject> expected = list(Objects.NIL);
            assertTrue(deepEqual(expected, res.args()), "Expected remaining args to equal expected");
        });
        sub("args with nil and block but block not at the end", () -> {
            List<RubyObject> args = list(new Proc(), Objects.NIL);

            Objects.ExtractBlockFromArgsResult res = Objects.extractBlockFromArgs(args);

            assertFalse(res.ok(), "Expected no block found");

            assertNull(res.block(), "Expected block to be nil");

            assertEquals(2, res.args().size(), "Expected remaining args to have length 2");

            List<RubyObject> expected = list(new Proc(), Objects.NIL);
            assertTrue(deepEqual(expected, res.args()), "Expected remaining args to equal expected");
        });
    }

    // go: object.TestProcCall
    @org.junit.jupiter.api.Order(72)
    @Test
    void testProcCall() throws Exception {
        sub("argument count not mandatory", () -> {
            Proc proc = new Proc();
            proc.parameters = new ArrayList<>(List.of(astParam("a")));
            proc.body = block();
            proc.env = Objects.newEnvironment();
            proc.argumentCountMandatory = false;
            BiFunction<Node, Environment, RubyObject> eval = (node, env) -> Objects.TRUE;
            CallContext_ context = ctx(Objects.NIL, Objects.newEnvironment(), eval);

            Result<RubyObject> r = call(() -> proc.call(context));
            checkError(r.err(), null);
        });
        sub("argument count mandatory", () -> {
            Proc proc = new Proc();
            proc.parameters = new ArrayList<>(List.of(astParam("a")));
            proc.body = block();
            proc.env = Objects.newEnvironment();
            proc.argumentCountMandatory = true;
            BiFunction<Node, Environment, RubyObject> eval = (node, env) -> Objects.TRUE;
            CallContext_ context = ctx(Objects.NIL, Objects.newEnvironment(), eval);

            Result<RubyObject> r = call(() -> proc.call(context));
            ArgumentError expected = Objects.newWrongNumberOfArgumentsError(1, 0);
            checkError(r.err(), expected);
        });
    }

    // ------------------------------------------------------------------
    // send_test.go
    // ------------------------------------------------------------------

    record SendCase(String method, RubyObject expectedResult, RuntimeException expectedError) {}

    // go: object.TestSend
    @org.junit.jupiter.api.Order(74)
    @Test
    void testSend() throws Exception {
        Map<String, RubyMethod> superMethods = methodMap(
                "a_super_method", Objects.publicMethod((c, a) -> Objects.TRUE),
                "a_private_super_method", Objects.privateMethod((c, a) -> Objects.FALSE));
        Map<String, RubyMethod> methods = methodMap(
                "a_method", Objects.publicMethod((c, a) -> Objects.TRUE),
                "another_method", Objects.publicMethod((c, a) -> Objects.FALSE),
                "a_private_method", Objects.privateMethod((c, a) -> Objects.FALSE));
        sub("normal object as context", () -> {
            CallContext_ context = ctx(testObj(classOf(
                    "base class",
                    Objects.newMethodSet(methods),
                    classOf("super class", Objects.newMethodSet(superMethods), Objects.basicObjectClass))));

            SendCase[] tests = {
                new SendCase("a_method", Objects.TRUE, null),
                new SendCase("another_method", Objects.FALSE, null),
                new SendCase("a_super_method", Objects.TRUE, null),
                new SendCase(
                        "a_private_method",
                        null,
                        Objects.newPrivateNoMethodError(context.receiver, "a_private_method")),
                new SendCase(
                        "a_private_super_method",
                        null,
                        Objects.newPrivateNoMethodError(context.receiver, "a_private_super_method")),
                new SendCase("unknown_method", null, Objects.newNoMethodError(context.receiver, "unknown_method")),
            };

            for (SendCase testCase : tests) {
                Result<RubyObject> r = call(() -> Objects.send(context, testCase.method()));

                checkError(cause(r.err()), testCase.expectedError());

                checkResult(r.value(), testCase.expectedResult());
            }
        });
        sub("self as context", () -> {
            CallContext_ context = ctx(self(
                    testObj(classOf(
                            "base class",
                            Objects.newMethodSet(methods),
                            classOf("super class", Objects.newMethodSet(superMethods), Objects.basicObjectClass))),
                    "main"));

            SendCase[] tests = {
                new SendCase("a_method", Objects.TRUE, null),
                new SendCase("another_method", Objects.FALSE, null),
                new SendCase("a_super_method", Objects.TRUE, null),
                new SendCase("a_private_method", Objects.FALSE, null),
                new SendCase("a_private_super_method", Objects.FALSE, null),
                new SendCase("unknown_method", null, Objects.newNoMethodError(context.receiver, "unknown_method")),
            };

            for (SendCase testCase : tests) {
                Result<RubyObject> r = call(() -> Objects.send(context, testCase.method()));

                assertTrue(
                        deepEqual(r.err(), testCase.expectedError()),
                        "Expected err to equal " + describe(testCase.expectedError()) + "\n\tgot\n" + describe(r.err()));

                assertTrue(
                        deepEqual(r.value(), testCase.expectedResult()),
                        "Expected result to equal " + toString(testCase.expectedResult()) + ", got " + toString(r.value()));
            }
        });
    }

    static Function addMethodFn() {
        Function fn = new Function();
        fn.parameters = params(param("x", null));
        fn.env = envOf(null);
        fn.body = null;
        return fn;
    }

    static Class_ baseClass() {
        return classOf("base class", Objects.newMethodSet(new LinkedHashMap<>()), Objects.objectClass);
    }

    // go: object.TestAddMethod
    @org.junit.jupiter.api.Order(75)
    @Test
    void testAddMethod() throws Exception {
        sub("vanilla object", () -> {
            TestRubyObject context = testObj(baseClass());

            Function fn = addMethodFn();

            RubyObject newContext = Objects.addMethod(context, "foo", fn);

            assertTrue(newContext.class_().methods().get("foo").isPresent(), "Expected object to have method foo");
        });
        sub("module object", () -> {
            Module_ context = new Module_();
            context.name = "A";
            context.class_ = Objects.newEigenclass(Objects.moduleClass, new LinkedHashMap<>());

            Function fn = addMethodFn();

            RubyObject newContext = Objects.addMethod(context, "foo", fn);

            Module_ module = assertInstanceOf(Module_.class, newContext, "Expected returned object to be a Module");

            assertTrue(module.class_().methods().get("foo").isPresent(), "Expected object to have method foo");
        });
        sub("class object", () -> {
            Class_ context = classOf("A", Objects.newMethodSet(new LinkedHashMap<>()), null);

            Function fn = addMethodFn();

            RubyObject newContext = Objects.addMethod(context, "foo", fn);

            Class_ class_ = assertInstanceOf(Class_.class, newContext, "Expected returned object to be a class");

            assertTrue(class_.methods().get("foo").isPresent(), "Expected object to have method foo");
        });
        sub("extended object", () -> {
            ExtendedObject context = new ExtendedObject();
            context.rubyObject = testObj(baseClass());
            context.class_ = Objects.newEigenclass(
                    Objects.objectClass, methodMap("bar", Objects.publicMethod((c, a) -> Objects.NIL)));

            Function fn = addMethodFn();

            RubyObject newContext = Objects.addMethod(context, "foo", fn);

            assertTrue(newContext.class_().methods().get("foo").isPresent(), "Expected object to have method foo");

            assertTrue(newContext.class_().methods().get("bar").isPresent(), "Expected object to have method bar");
        });
        sub("vanilla self object", () -> {
            TestRubyObject vanillaObject = testObj(baseClass());
            vanillaObject.name = "main";
            Self context = new Self();
            context.rubyObject = vanillaObject;

            Function fn = addMethodFn();

            RubyObject newContext = Objects.addMethod(context, "foo", fn);

            assertTrue(newContext.class_().methods().get("foo").isPresent(), "Expected object to have method foo");

            Self returnedSelf = assertInstanceOf(Self.class, newContext, "Expected returned object to be self");

            assertSame(context, returnedSelf, "Expected input and return context to be the same");

            RubyObject extendedRubyObject =
                    assertInstanceOf(ExtendedObject.class, returnedSelf.rubyObject).rubyObject;

            assertTrue(
                    deepEqual(vanillaObject, extendedRubyObject),
                    "Expected wrapped extended object to equal vanillaObject");
        });
        sub("extended self object", () -> {
            ExtendedObject inner = new ExtendedObject();
            inner.rubyObject = testObj(baseClass());
            inner.class_ = Objects.newEigenclass(
                    Objects.objectClass, methodMap("bar", Objects.publicMethod((c, a) -> Objects.NIL)));
            Self context = self(inner, "main");

            Function fn = addMethodFn();

            RubyObject newContext = Objects.addMethod(context, "foo", fn);

            assertTrue(newContext.class_().methods().get("foo").isPresent(), "Expected object to have method foo");

            assertTrue(newContext.class_().methods().get("bar").isPresent(), "Expected object to have method bar");

            Self returnedSelf = assertInstanceOf(Self.class, newContext, "Expected returned object to be self");

            assertSame(context, returnedSelf, "Expected input and return context to be the same");
        });
    }

    // ------------------------------------------------------------------
    // string_test.go
    // ------------------------------------------------------------------

    // go: object.TestString_hashKey
    @org.junit.jupiter.api.Order(76)
    @Test
    void testStringHashKey() {
        String_ hello1 = str("Hello World");
        String_ hello2 = str("Hello World");
        String_ diff1 = str("My name is johnny");
        String_ diff2 = str("My name is johnny");

        assertEquals(hello2.hashKey(), hello1.hashKey(), "strings with same content have different hash keys");

        assertEquals(diff2.hashKey(), diff1.hashKey(), "strings with same content have different hash keys");

        assertNotEquals(diff1.hashKey(), hello1.hashKey(), "strings with different content have same hash keys");
    }

    // go: object.Test_stringify
    @org.junit.jupiter.api.Order(77)
    @Test
    void testStringify() throws Exception {
        sub("object with regular `to_s`", () -> {
            Symbol obj = sym("sym");

            Result<String> r = call(() -> Objects.stringify(obj));

            checkError(r.err(), null);

            assertEquals("sym", r.value(), "Expected stringify to return 'sym'");
        });
        sub("object with `to_s` returning not string", () -> {
            Objects.MethodFn toS = (c, a) -> integer(42);
            ExtendedObject obj = new ExtendedObject();
            obj.rubyObject = new Object_();
            obj.class_ = Objects.newEigenclass(Objects.objectClass, methodMap("to_s", Objects.publicMethod(toS)));
            obj.environment = Objects.newEnvironment();

            Result<String> r = call(() -> Objects.stringify(obj));

            checkError(
                    r.err(),
                    Objects.newTypeError("can't convert Object to String (Object#to_s gives Integer)"));
        });
        sub("object without `to_s`", () -> {
            BasicObject obj = new BasicObject();

            Result<String> r = call(() -> Objects.stringify(obj));

            checkError(r.err(), Objects.newTypeError("can't convert BasicObject into String"));
        });
    }

    // go: object.TestStringAdd
    @org.junit.jupiter.api.Order(78)
    @Test
    void testStringAdd() {
        runOpCases(
                Objects::stringAdd,
                () -> str("foo"),
                opCase(args(str(" bar")), str("foo bar"), null),
                opCase(
                        args(integer(3)),
                        null,
                        Objects.newImplicitConversionTypeError(new String_(), new Integer_())));
    }

    // ------------------------------------------------------------------
    // symbol_test.go
    // ------------------------------------------------------------------

    // go: object.TestSymbol_hashKey
    @org.junit.jupiter.api.Order(79)
    @Test
    void testSymbolHashKey() {
        Symbol hello1 = sym("Hello World");
        Symbol hello2 = sym("Hello World");
        Symbol diff1 = sym("My name is johnny");
        Symbol diff2 = sym("My name is johnny");

        assertEquals(hello2.hashKey(), hello1.hashKey(), "strings with same content have different hash keys");

        assertEquals(diff2.hashKey(), diff1.hashKey(), "strings with same content have different hash keys");

        assertNotEquals(diff1.hashKey(), hello1.hashKey(), "strings with different content have same hash keys");
    }

    // go: object.TestSymbolToS
    @org.junit.jupiter.api.Order(80)
    @Test
    void testSymbolToS() {
        CallContext_ context = ctx(sym("foo"));

        Result<RubyObject> r = call(() -> Objects.symbolToS(context));

        checkError(r.err(), null);

        String_ expected = str("foo");

        checkResult(r.value(), expected);
    }
}
