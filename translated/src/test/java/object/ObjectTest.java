package object;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.junit.jupiter.api.DynamicContainer.dynamicContainer;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicContainer;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class ObjectTest {

    // ======== shared helpers (no Go counterpart unless marked) ========

    /** Go {@code (RubyObject, error)} result of a call: {@code err} is the thrown RuntimeException, else null. */
    record Result(RubyObject result, Throwable err) {}

    /**
     * Calls a translated {@code (T, error)} function. Catches only RuntimeException (the translated Go errors),
     * never Error, so the TODO stubs are never caught.
     */
    static Result call(Supplier<RubyObject> f) {
        try {
            return new Result(f.get(), null);
        } catch (RuntimeException e) {
            return new Result(null, e);
        }
    }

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

    static void assertDeepEqual(Object expected, Object actual) {
        if (!deepEqual(expected, actual)) {
            fail("Expected\n" + expected + "\n\tgot\n" + actual);
        }
    }

    /** Go {@code &Integer{Value: v}} literal (does not call project code). */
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

    /** Go {@code &Boolean{Value: v}} literal. */
    static Boolean_ bool(boolean v) {
        Boolean_ o = new Boolean_();
        o.value = v;
        return o;
    }

    /** Go {@code &Array{Elements: …}} literal. */
    static Array arrayOf(RubyObject... elements) {
        Array o = new Array();
        o.elements = new ArrayList<>(Arrays.asList(elements));
        return o;
    }

    /** Go {@code &callContext{env: …, eval: …, receiver: …}} literal; pass null for fields the Go literal leaves out. */
    static callContext_ callContext(
            Environment env, BiFunction<ast.Node, Environment, RubyObject> eval, RubyObject receiver) {
        callContext_ c = new callContext_();
        c.env = env;
        c.eval = eval;
        c.receiver = receiver;
        return c;
    }

    // go: object.mustCall
    static RubyObject mustCall(RubyObject obj) {
        // Go panics on a non-nil error; here the failing call has already thrown.
        return obj;
    }

    // go: object.checkError
    static void checkError(Throwable actual, Throwable expected) {
        if (!deepEqual(expected, actual)) {
            fail("Expected error to equal\n" + describe(expected) + "\n\tgot\n" + describe(actual));
        }
    }

    private static String describe(Throwable e) {
        return e == null ? "<nil>" : e.getClass().getSimpleName() + ":" + e;
    }

    // go: object.checkResult
    static void checkResult(RubyObject actual, RubyObject expected) {
        if (!deepEqual(expected, actual)) {
            fail("Expected result to equal " + toString(expected) + ", got " + toString(actual));
        }
    }

    // go: object.toString
    static String toString(RubyObject obj) {
        if (obj == null) {
            return "nil";
        }
        return obj.inspect();
    }

    // go: object.testRubyObject
    static final class testRubyObject implements RubyObject {
        RubyClassObject class_;
        String name = "";

        // go: object.testRubyObject.Type
        public String type() {
            return "TEST_OBJECT";
        }

        // go: object.testRubyObject.Inspect
        public String inspect() {
            return "TEST OBJECT";
        }

        // go: object.testRubyObject.Class
        public RubyClass class_() {
            if (class_ != null) {
                return class_;
            }
            return ObjectPackage.objectClass;
        }
    }

    // ======== tests ========

    /** Lazily built, cached value: a Go variable shared by the sub-tests whose construction may reach a stub. */
    private static final class misc_Memo<T> implements Supplier<T> {
        private final Supplier<T> init;
        private T value;
        private boolean done;

        misc_Memo(Supplier<T> init) {
            this.init = init;
        }

        @Override
        public T get() {
            if (!done) {
                value = init.get();
                done = true;
            }
            return value;
        }
    }

    // ---- array_test.go ----

    // go: object.TestArrayPush
    @org.junit.jupiter.api.Order(1)
    @TestFactory
    Stream<DynamicTest> TestArrayPush() {
        return Stream.of(
            dynamicTest("one argument", () -> {
                Array array = new Array();
                Environment env = ObjectPackage.newEnvironment();
                callContext_ context = callContext(env, null, array);

                Result r = call(() -> ObjectPackage.arrayPush(context, integer(17)));

                checkError(r.err(), null);

                Array expectedResult = arrayOf(integer(17));

                checkResult(r.result(), expectedResult);

                assertDeepEqual(expectedResult, array);
            }),
            dynamicTest("more than one argument", () -> {
                Array array = new Array();
                Environment env = ObjectPackage.newEnvironment();
                callContext_ context = callContext(env, null, array);

                Result r = call(() -> ObjectPackage.arrayPush(
                    context, integer(17), ObjectPackage.NIL, ObjectPackage.TRUE, ObjectPackage.FALSE));

                checkError(r.err(), null);

                Array expectedResult =
                    arrayOf(integer(17), ObjectPackage.NIL, ObjectPackage.TRUE, ObjectPackage.FALSE);

                checkResult(r.result(), expectedResult);

                assertDeepEqual(expectedResult, array);
            }));
    }

    // go: object.TestArrayUnshift
    @org.junit.jupiter.api.Order(2)
    @TestFactory
    Stream<DynamicTest> TestArrayUnshift() {
        return Stream.of(
            dynamicTest("one argument", () -> {
                Array array = arrayOf(str("first element"));
                Environment env = ObjectPackage.newEnvironment();
                callContext_ context = callContext(env, null, array);

                Result r = call(() -> ObjectPackage.arrayUnshift(context, integer(17)));

                checkError(r.err(), null);

                Array expectedResult = arrayOf(integer(17), str("first element"));

                checkResult(r.result(), expectedResult);

                assertDeepEqual(expectedResult, array);
            }),
            dynamicTest("more than one argument", () -> {
                Array array = arrayOf(str("first element"));
                Environment env = ObjectPackage.newEnvironment();
                callContext_ context = callContext(env, null, array);

                Result r = call(() -> ObjectPackage.arrayUnshift(
                    context, integer(17), ObjectPackage.NIL, ObjectPackage.TRUE, ObjectPackage.FALSE));

                checkError(r.err(), null);

                Array expectedResult = arrayOf(
                    integer(17), ObjectPackage.NIL, ObjectPackage.TRUE, ObjectPackage.FALSE, str("first element"));

                checkResult(r.result(), expectedResult);

                assertDeepEqual(expectedResult, array);
            }));
    }

    // ---- basic_object_test.go ----

    // go: object.TestBasicObjectMethodMissing
    @org.junit.jupiter.api.Order(3)
    @Test
    void TestBasicObjectMethodMissing() {
        callContext_ context = callContext(null, null, ObjectPackage.NIL);
        Result r = call(() -> ObjectPackage.basicObjectMethodMissing(context, sym("foo")));

        checkResult(r.result(), null);

        NoMethodError expected = ObjectPackage.newNoMethodError(ObjectPackage.NIL, "foo");

        checkError(r.err(), expected);
    }

    // go: object.TestBasicObjectInitialize
    @org.junit.jupiter.api.Order(4)
    @Test
    void TestBasicObjectInitialize() {
        classInstance instance = new classInstance();
        instance.class_ = ObjectPackage.basicObjectClass;
        Self self = new Self();
        self.rubyObject = instance;
        self.name = "BasicObject";
        callContext_ context = callContext(null, null, self);

        Result r = call(() -> ObjectPackage.basicObjectInitialize(context));

        checkError(r.err(), null);

        checkResult(r.result(), context.receiver());
    }

    // ---- boolean_test.go ----

    // go: object.TestBoolean_hashKey
    @org.junit.jupiter.api.Order(5)
    @Test
    void TestBoolean_hashKey() {
        Boolean_ hello1 = bool(true);
        Boolean_ hello2 = bool(true);
        Boolean_ diff1 = bool(false);
        Boolean_ diff2 = bool(false);

        assertEquals(hello1.hashKey(), hello2.hashKey(), "strings with same content have different hash keys");

        assertEquals(diff1.hashKey(), diff2.hashKey(), "strings with same content have different hash keys");

        assertNotEquals(hello1.hashKey(), diff1.hashKey(), "strings with different content have same hash keys");
    }

    private record boolean_Case(RubyObject[] arguments, RubyObject result, Throwable err) {}

    // go: object.TestBooleanEq
    @org.junit.jupiter.api.Order(6)
    @Test
    void TestBooleanEq() {
        List<boolean_Case> tests = List.of(
            new boolean_Case(new RubyObject[] {ObjectPackage.FALSE}, ObjectPackage.FALSE, null),
            new boolean_Case(new RubyObject[] {ObjectPackage.TRUE}, ObjectPackage.TRUE, null),
            new boolean_Case(new RubyObject[] {str("")}, ObjectPackage.FALSE, null),
            new boolean_Case(new RubyObject[] {integer(0)}, ObjectPackage.FALSE, null));

        for (boolean_Case testCase : tests) {
            callContext_ context = callContext(null, null, ObjectPackage.TRUE);

            Result r = call(() -> ObjectPackage.booleanEq(context, testCase.arguments()));

            checkError(r.err(), testCase.err());

            checkResult(r.result(), testCase.result());
        }
    }

    // go: object.TestBooleanNeq
    @org.junit.jupiter.api.Order(7)
    @Test
    void TestBooleanNeq() {
        List<boolean_Case> tests = List.of(
            new boolean_Case(new RubyObject[] {ObjectPackage.FALSE}, ObjectPackage.TRUE, null),
            new boolean_Case(new RubyObject[] {ObjectPackage.TRUE}, ObjectPackage.FALSE, null),
            new boolean_Case(new RubyObject[] {str("")}, ObjectPackage.TRUE, null),
            new boolean_Case(new RubyObject[] {integer(0)}, ObjectPackage.TRUE, null));

        for (boolean_Case testCase : tests) {
            callContext_ context = callContext(null, null, ObjectPackage.TRUE);

            Result r = call(() -> ObjectPackage.booleanNeq(context, testCase.arguments()));

            checkError(r.err(), testCase.err());

            checkResult(r.result(), testCase.result());
        }
    }

    // ---- class_test.go ----

    // go: object.TestNewClass
    @org.junit.jupiter.api.Order(8)
    @TestFactory
    Stream<DynamicTest> TestNewClass() {
        return Stream.of(
            dynamicTest("full constructor use", () -> {
                RubyClassObject superClass = ObjectPackage.arrayClass;
                Environment env = ObjectPackage.newEnvironment();

                RubyClassObject classObject = ObjectPackage.newClass("Abc", superClass, env);

                class_ cls = assertInstanceOf(class_.class, classObject, "Expected returned object to be a class");

                SettableMethodSet expectedInstanceMethodSet = ObjectPackage.newMethodSet(new HashMap<>());
                assertDeepEqual(expectedInstanceMethodSet, cls.instanceMethods);

                assertDeepEqual(superClass, cls.superClass);

                SettableMethodSet expectedClassMethodSet = ObjectPackage.newMethodSet(new HashMap<>());
                MethodSet actualClassMethods = cls.class_.methods();
                assertDeepEqual(expectedClassMethodSet, actualClassMethods);
            }),
            dynamicTest("missing env", () -> {
                RubyClassObject superClass = ObjectPackage.arrayClass;

                RubyClassObject classObject = ObjectPackage.newClass("Abc", superClass, null);

                class_ cls = assertInstanceOf(class_.class, classObject, "Expected returned object to be a class");

                SettableMethodSet expectedInstanceMethodSet = ObjectPackage.newMethodSet(new HashMap<>());
                assertDeepEqual(expectedInstanceMethodSet, cls.instanceMethods);
            }));
    }

    private static class_ class_Named(String name) {
        class_ c = new class_();
        c.name = name;
        return c;
    }

    // go: object.TestClassInspect
    @org.junit.jupiter.api.Order(9)
    @Test
    void TestClassInspect() {
        class_ context = class_Named("Foo");

        String actual = context.inspect();

        String expected = "Foo";

        assertEquals(expected, actual);
    }

    // go: object.TestClass_hashKey
    @org.junit.jupiter.api.Order(10)
    @Test
    void TestClass_hashKey() {
        class_ hello1 = class_Named("Hello World");
        class_ hello2 = class_Named("Hello World");
        class_ diff1 = class_Named("My name is johnny");
        class_ diff2 = class_Named("My name is johnny");

        assertEquals(hello1.hashKey(), hello2.hashKey(), "strings with same content have different hash keys");

        assertEquals(diff1.hashKey(), diff2.hashKey(), "strings with same content have different hash keys");

        assertNotEquals(hello1.hashKey(), diff1.hashKey(), "strings with different content have same hash keys");
    }

    // go: object.TestClassInstanceInspect
    @org.junit.jupiter.api.Order(11)
    @Test
    void TestClassInstanceInspect() {
        classInstance context = new classInstance();
        context.class_ = class_Named("Foo");

        String actual = context.inspect();

        // Go: fmt.Sprintf("#<Foo:%p>", context) -- the pointer text (0x + hex address) cannot be reproduced for a
        // Java object, so the fixed parts are compared exactly and the address must be a 0x-prefixed hex number.
        assertTrue(actual.matches("#<Foo:0x[0-9a-fA-F]+>"), () -> "Expected Inspect to equal #<Foo:%p>, got \"" + actual + "\"");
    }

    // go: object.TestClassClass
    @org.junit.jupiter.api.Order(12)
    @Test
    void TestClassClass() {
        class_ clazz = new class_();

        class_ context = new class_();
        context.class_ = clazz;

        RubyClass actual = context.class_();

        class_ expected = clazz;

        assertDeepEqual(expected, actual);
    }

    // go: object.TestClassSuperClass
    @org.junit.jupiter.api.Order(13)
    @Test
    void TestClassSuperClass() {
        class_ context = new class_();
        context.superClass = ObjectPackage.basicObjectClass;

        RubyClass actual = context.superClass();

        RubyClassObject expected = ObjectPackage.basicObjectClass;

        assertDeepEqual(expected, actual);
    }

    // go: object.TestClassMethods
    @org.junit.jupiter.api.Order(14)
    @Test
    void TestClassMethods() {
        Map<String, RubyMethod> contextMethods = new HashMap<>();
        contextMethods.put("a_method", null);

        class_ context = new class_();
        context.instanceMethods = ObjectPackage.newMethodSet(contextMethods);

        MethodSet actual = context.methods();

        SettableMethodSet expected = ObjectPackage.newMethodSet(contextMethods);

        assertDeepEqual(expected, actual);
    }

    // go: object.TestClassType
    @org.junit.jupiter.api.Order(15)
    @Test
    void TestClassType() {
        class_ context = new class_();

        String actual = context.type();

        String expected = ObjectPackage.CLASS_OBJ;

        assertEquals(expected, actual);
    }

    // go: object.TestClassSuperclass
    @org.junit.jupiter.api.Order(16)
    @TestFactory
    Stream<DynamicTest> TestClassSuperclass() {
        return Stream.of(
            dynamicTest("anything else than BasicObject", () -> {
                class_ receiver = new class_();
                receiver.superClass = ObjectPackage.objectClass;
                callContext_ context = callContext(null, null, receiver);

                Result r = call(() -> ObjectPackage.classSuperclass(context));
                assertNull(r.err(), () -> "Expected no error, got " + r.err());

                assertInstanceOf(class_.class, r.result(), "Expected Class object");
            }),
            dynamicTest("BasicObject", () -> {
                callContext_ context = callContext(null, null, ObjectPackage.basicObjectClass);

                Result r = call(() -> ObjectPackage.classSuperclass(context));
                assertNull(r.err(), () -> "Expected no error, got " + r.err());

                assertInstanceOf(nilObject.class, r.result(), "Expected Nil object");
            }),
            dynamicTest("Eigenclass", () -> {
                class_ receiver = new class_();
                receiver.superClass = ObjectPackage.newEigenclass(ObjectPackage.objectClass, null);
                callContext_ context = callContext(null, null, receiver);

                Result r = call(() -> ObjectPackage.classSuperclass(context));
                assertNull(r.err(), () -> "Expected no error, got " + r.err());

                assertInstanceOf(eigenclass.class, r.result(), "Expected eigenClass object");
            }));
    }

    // go: object.TestClassNew
    @org.junit.jupiter.api.Order(17)
    @Test
    void TestClassNew() {
        CallContext[] initializeContext = new CallContext[1];
        RubyObject[][] initializeArgs = new RubyObject[1][];
        int[] callCount = {0};
        MethodFunc initializeStub = (context, args) -> {
            callCount[0]++;
            initializeContext[0] = context;
            initializeArgs[0] = args;
            return context.receiver();
        };
        Map<String, RubyMethod> instanceMethods = new HashMap<>();
        instanceMethods.put("initialize", ObjectPackage.privateMethod(initializeStub));
        class_ fooClass = ObjectPackage.newClass_("Foo", ObjectPackage.objectClass, instanceMethods, null, ObjectPackage.defaultBuilder);
        Environment env = ObjectPackage.newEnvironment();
        env.set("Class", ObjectPackage.classClass);
        env.set("Foo", fooClass);
        callContext_ context = callContext(env, (node, e) -> null, fooClass);

        RubyObject[] args = {str("foo"), sym("bar"), integer(7)};

        Result r = call(() -> ObjectPackage.classNew(context, args));
        assertNull(r.err(), () -> "Expected no error, got " + r.err());

        classInstance instance = assertInstanceOf(classInstance.class, r.result(), "Expected classInstance object");

        assertDeepEqual(instance.class_, context.receiver);
        assertEquals(1, callCount[0], "Expected `initialize` of Foo class to be called once");

        assertDeepEqual(args, initializeArgs[0]);

        Self expectedReceiver = new Self();
        expectedReceiver.rubyObject = instance;
        expectedReceiver.name = "Foo";
        assertDeepEqual(expectedReceiver, initializeContext[0].receiver());

        assertDeepEqual(context.env(), initializeContext[0].env());
    }

    // go: object.TestClassInitialize
    @org.junit.jupiter.api.Order(18)
    @Test
    void TestClassInitialize() {
        Environment env = ObjectPackage.newEnvironment();
        classInstance receiver = new classInstance();
        receiver.class_ = class_Named("Foo");
        callContext_ context = callContext(env, null, receiver);

        Result r = call(() -> ObjectPackage.classInitialize(context, str("foo"), sym("bar"), integer(7)));
        assertNull(r.err(), () -> "Expected no error, got " + r.err());

        classInstance instance = assertInstanceOf(classInstance.class, r.result(), "Expected classInstance object");

        assertDeepEqual(instance, context.receiver());
    }

    // ---- exception_test.go ----

    private static Exception_ exception_New(String message) {
        Exception_ e = new Exception_();
        e.message = message;
        return e;
    }

    // go: object.TestExceptionInitialize
    @org.junit.jupiter.api.Order(29)
    @TestFactory
    Stream<DynamicNode> TestExceptionInitialize() {
        Supplier<callContext_> context = new misc_Memo<>(() -> {
            Self self = new Self();
            self.rubyObject = new Exception_();
            return callContext(ObjectPackage.newMainEnvironment(), null, self);
        });
        return Stream.<DynamicNode>of(
            dynamicTest("without args", () -> {
                Result r = call(() -> ObjectPackage.exceptionInitialize(context.get()));

                checkError(r.err(), null);

                checkResult(r.result(), exception_New("Exception"));
            }),
            dynamicContainer("with arg", Stream.of(
                dynamicTest("string", () -> {
                    Result r = call(() -> ObjectPackage.exceptionInitialize(context.get(), str("err")));

                    checkError(r.err(), null);

                    checkResult(r.result(), exception_New("err"));
                }),
                dynamicTest("other object", () -> {
                    Result r = call(() -> ObjectPackage.exceptionInitialize(context.get(), sym("symbol")));

                    checkError(r.err(), null);

                    checkResult(r.result(), exception_New("symbol"));
                }))));
    }

    // go: object.TestExceptionClassException
    @org.junit.jupiter.api.Order(30)
    @TestFactory
    Stream<DynamicTest> TestExceptionClassException() {
        Supplier<callContext_> context = new misc_Memo<>(
            () -> callContext(ObjectPackage.newMainEnvironment(), null, ObjectPackage.exceptionClass));
        return Stream.of(
            dynamicTest("without args", () -> {
                Result r = call(() -> ObjectPackage.exceptionClassException(context.get()));

                checkError(r.err(), null);

                checkResult(r.result(), exception_New("Exception"));
            }),
            dynamicTest("with arg", () -> {
                Result r = call(() -> ObjectPackage.exceptionClassException(context.get(), str("err")));

                checkError(r.err(), null);

                checkResult(r.result(), exception_New("err"));
            }));
    }

    // go: object.TestExceptionException
    @org.junit.jupiter.api.Order(31)
    @TestFactory
    Stream<DynamicTest> TestExceptionException() {
        Exception_ contextObject = exception_New("x");
        Supplier<callContext_> context =
            new misc_Memo<>(() -> callContext(ObjectPackage.newMainEnvironment(), null, contextObject));
        return Stream.of(
            dynamicTest("without args", () -> {
                Result r = call(() -> ObjectPackage.exceptionException(context.get()));

                checkError(r.err(), null);

                assertSame(contextObject, r.result(), "Expected result to pointer equal context");
                checkResult(r.result(), exception_New("x"));
            }),
            dynamicTest("with arg", () -> {
                Result r = call(() -> ObjectPackage.exceptionException(context.get(), str("x")));

                checkError(r.err(), null);

                assertSame(contextObject, r.result(), "Expected result to pointer equal context");

                checkResult(r.result(), exception_New("x"));
            }),
            dynamicTest("with arg but different message", () -> {
                Result r = call(() -> ObjectPackage.exceptionException(context.get(), str("err")));

                checkError(r.err(), null);

                checkResult(r.result(), exception_New("err"));
            }));
    }

    // go: object.TestExceptionToS
    @org.junit.jupiter.api.Order(32)
    @Test
    void TestExceptionToS() {
        Exception_ contextObject = exception_New("x");
        callContext_ context = callContext(ObjectPackage.newMainEnvironment(), null, contextObject);

        Result r = call(() -> ObjectPackage.exceptionToS(context));

        checkError(r.err(), null);

        checkResult(r.result(), str("x"));
    }

    // ---- file_test.go ----

    private static Self file_Receiver() {
        Self s = new Self();
        s.rubyObject = ObjectPackage.fileClass;
        s.name = "File";
        return s;
    }

    // go: object.TestFileExpandPath
    @org.junit.jupiter.api.Order(33)
    @TestFactory
    Stream<DynamicTest> TestFileExpandPath() {
        return Stream.of(
            dynamicTest("one arg flavour", () -> {
                Environment env = ObjectPackage.newEnvironment();
                callContext_ context = callContext(env, null, file_Receiver());
                String_ filename = str("./fixtures/testfile.rb");

                Result r = call(() -> ObjectPackage.fileExpandPath(context, filename));

                checkError(r.err(), null);

                String cwd = java.nio.file.Path.of("").toAbsolutePath().toString(); // os.Getwd
                String_ expected = str(cwd + "/fixtures/testfile.rb");

                checkResult(r.result(), expected);
            }),
            dynamicTest("two arg flavour", () -> {
                Environment env = ObjectPackage.newEnvironment();
                callContext_ context = callContext(env, null, file_Receiver());
                String_ filename = str("../../main.go");
                String_ dirname = str("object/fixtures/");

                Result r = call(() -> ObjectPackage.fileExpandPath(context, filename, dirname));

                checkError(r.err(), null);

                String cwd = java.nio.file.Path.of("").toAbsolutePath().toString(); // os.Getwd
                String_ expected = str(cwd + "/main.go");

                checkResult(r.result(), expected);
            }));
    }

    // go: object.TestFileDirname
    @org.junit.jupiter.api.Order(34)
    @Test
    void TestFileDirname() {
        callContext_ context = callContext(ObjectPackage.newEnvironment(), null, file_Receiver());
        String_ filename = str("/var/log/foo.log");

        Result r = call(() -> ObjectPackage.fileDirname(context, filename));

        checkError(r.err(), null);

        String_ expected = str("/var/log");

        checkResult(r.result(), expected);
    }

    // ---- hash_test.go ----

    // go: object.TestHashSet
    @org.junit.jupiter.api.Order(35)
    @TestFactory
    Stream<DynamicTest> TestHashSet() {
        return Stream.of(
            dynamicTest("Set on initialized hash", () -> {
                Hash hash = new Hash();
                hash.hashMap = new HashMap<>();

                String_ key = str("foo");
                Integer_ value = integer(42);

                RubyObject result = hash.set(key, value);

                assertEquals(1, hash.hashMap.size(), "Expected hashMap to contain 1 item");

                List<hashPair> values = new ArrayList<>(hash.hashMap.values());

                assertDeepEqual(values.get(0).key(), key);
                assertDeepEqual(values.get(0).value(), value);

                assertDeepEqual(result, value);
            }),
            dynamicTest("Set on uninitialized hash", () -> {
                Hash hash = new Hash();

                String_ key = str("foo");
                Integer_ value = integer(42);

                RubyObject result = hash.set(key, value);

                assertNotNull(hash.hashMap, "Expected hashMap to contain 1 item");
                assertEquals(1, hash.hashMap.size(), "Expected hashMap to contain 1 item");

                List<hashPair> values = new ArrayList<>(hash.hashMap.values());

                assertDeepEqual(values.get(0).key(), key);
                assertDeepEqual(values.get(0).value(), value);

                assertDeepEqual(result, value);
            }));
    }

    // go: object.TestHashGet
    @org.junit.jupiter.api.Order(36)
    @TestFactory
    Stream<DynamicTest> TestHashGet() {
        return Stream.of(
            dynamicTest("value found", () -> {
                String_ key = str("foo");
                Integer_ value = integer(42);

                Hash hash = new Hash();
                hash.hashMap = new HashMap<>();
                hash.hashMap.put(key.hashKey(), new hashPair(key, value));

                Optional<RubyObject> result = hash.get(key);

                assertTrue(result.isPresent(), "Expected returned bool to be true, got false");

                assertDeepEqual(result.get(), value);
            }),
            dynamicTest("value not found", () -> {
                String_ key = str("foo");

                Hash hash = new Hash();
                hash.hashMap = new HashMap<>();

                Optional<RubyObject> result = hash.get(key);

                assertTrue(result.isEmpty(), "Expected returned bool to be false, got true");
            }),
            dynamicTest("on uninitalized hash", () -> {
                String_ key = str("foo");

                Hash hash = new Hash();

                Optional<RubyObject> result = hash.get(key);

                assertTrue(result.isEmpty(), "Expected returned bool to be false, got true");
            }));
    }

    // go: object.TestHashMap
    @org.junit.jupiter.api.Order(37)
    @TestFactory
    Stream<DynamicTest> TestHashMap() {
        return Stream.of(
            dynamicTest("on initialized hash", () -> {
                String_ key = str("foo");
                Integer_ value = integer(42);

                Hash hash = new Hash();
                hash.hashMap = new HashMap<>();
                hash.hashMap.put(key.hashKey(), new hashPair(key, value));

                Map<RubyObject, RubyObject> result = hash.map();

                Map<String, RubyObject> expected = new HashMap<>();
                expected.put("foo", value);
                Map<String, RubyObject> actual = new HashMap<>();
                if (result != null) { // Go ranges over a nil map without error
                    for (Map.Entry<RubyObject, RubyObject> e : result.entrySet()) {
                        actual.put(e.getKey().inspect(), e.getValue());
                    }
                }

                assertDeepEqual(expected, actual);
            }),
            dynamicTest("on uninitialized hash", () -> {
                Hash hash = new Hash();

                Map<RubyObject, RubyObject> result = hash.map();

                Map<String, RubyObject> expected = new HashMap<>();
                Map<String, RubyObject> actual = new HashMap<>();
                if (result != null) { // Go ranges over a nil map without error
                    for (Map.Entry<RubyObject, RubyObject> e : result.entrySet()) {
                        actual.put(e.getKey().inspect(), e.getValue());
                    }
                }

                assertDeepEqual(expected, actual);
            }));
    }

    // go: object.Test_hash
    @org.junit.jupiter.api.Order(38)
    @TestFactory
    Stream<DynamicTest> Test_hash() {
        return Stream.of(
            dynamicTest("hashable object", () -> {
                String_ obj = str("bar");

                hashKey key = ObjectPackage.hash(obj);

                assertEquals(obj.hashKey(), key, () -> "Expected to get the same hashKey as from the hashKey fn, got " + key);
            }),
            dynamicTest("object which is not hashable", () -> {
                basicObject obj = new basicObject();

                hashKey key = ObjectPackage.hash(obj);

                String expectedKeyType = obj.type();

                assertEquals(expectedKeyType, key.type(), () -> "Expected to get the same hashKey Type as the object Type, got " + key.type());

                basicObject obj2 = new basicObject();

                hashKey key2 = ObjectPackage.hash(obj2);

                assertNotEquals(key, key2, "Expected different keys for different object instances");
            }));
    }

    // ---- method_set_test.go ----

    private record methodSet_Case(int arity, RubyObject[] arguments, RubyObject result, Throwable err) {}

    // go: object.TestWithArity
    @org.junit.jupiter.api.Order(62)
    @Test
    void TestWithArity() {
        RubyMethod wrappedMethod = ObjectPackage.publicMethod((context, args) -> ObjectPackage.newInteger(1));

        List<methodSet_Case> tests = List.of(
            new methodSet_Case(1, new RubyObject[] {ObjectPackage.NIL}, ObjectPackage.newInteger(1), null),
            new methodSet_Case(
                1,
                new RubyObject[] {ObjectPackage.NIL, ObjectPackage.NIL},
                null,
                ObjectPackage.newWrongNumberOfArgumentsError(1, 2)),
            new methodSet_Case(
                2,
                new RubyObject[] {ObjectPackage.NIL},
                null,
                ObjectPackage.newWrongNumberOfArgumentsError(2, 1)));

        for (methodSet_Case testCase : tests) {
            RubyMethod fn = ObjectPackage.withArity(testCase.arity(), wrappedMethod);
            callContext_ context = callContext(null, null, ObjectPackage.NIL);

            Result r = call(() -> fn.call(context, testCase.arguments()));

            checkResult(r.result(), testCase.result());

            checkError(r.err(), testCase.err());
        }
    }

    // ---- nil_test.go ----

    // go: object.TestNilIsNil
    @org.junit.jupiter.api.Order(70)
    @Test
    void TestNilIsNil() {
        callContext_ context = callContext(null, null, ObjectPackage.NIL);

        Result r = call(() -> ObjectPackage.nilIsNil(context));

        checkError(r.err(), null);

        Boolean_ boolean_ = assertInstanceOf(Boolean_.class, r.result(), "Expected Boolean");

        assertTrue(boolean_.value, "Expected true, got false");
    }

    // ---- string_test.go ----

    // go: object.TestString_hashKey
    @org.junit.jupiter.api.Order(76)
    @Test
    void TestString_hashKey() {
        String_ hello1 = str("Hello World");
        String_ hello2 = str("Hello World");
        String_ diff1 = str("My name is johnny");
        String_ diff2 = str("My name is johnny");

        assertEquals(hello1.hashKey(), hello2.hashKey(), "strings with same content have different hash keys");

        assertEquals(diff1.hashKey(), diff2.hashKey(), "strings with same content have different hash keys");

        assertNotEquals(hello1.hashKey(), diff1.hashKey(), "strings with different content have same hash keys");
    }

    // go: object.Test_stringify
    @org.junit.jupiter.api.Order(77)
    @TestFactory
    Stream<DynamicTest> Test_stringify() {
        return Stream.of(
            dynamicTest("object with regular `to_s`", () -> {
                Symbol obj = sym("sym");

                String[] res = new String[1];
                Result r = call(() -> {
                    res[0] = ObjectPackage.stringify(obj);
                    return null;
                });

                checkError(r.err(), null);

                assertEquals("sym", res[0], () -> "Expected stringify to return 'sym', got \"" + res[0] + "\"");
            }),
            dynamicTest("object with `to_s` returning not string", () -> {
                MethodFunc toS = (context, args) -> integer(42);
                Map<String, RubyMethod> methods = new HashMap<>();
                methods.put("to_s", ObjectPackage.publicMethod(toS));
                extendedObject obj = new extendedObject();
                obj.rubyObject = new Object_();
                obj.class_ = ObjectPackage.newEigenclass(ObjectPackage.objectClass, methods);
                obj.environment = ObjectPackage.newEnvironment();

                Result r = call(() -> {
                    ObjectPackage.stringify(obj);
                    return null;
                });

                checkError(r.err(), ObjectPackage.newTypeError(
                    "can't convert Object to String (Object#to_s gives Integer)"));
            }),
            dynamicTest("object without `to_s`", () -> {
                basicObject obj = new basicObject();

                Result r = call(() -> {
                    ObjectPackage.stringify(obj);
                    return null;
                });

                checkError(r.err(), ObjectPackage.newTypeError("can't convert BasicObject into String"));
            }));
    }

    private record string_Case(RubyObject[] arguments, RubyObject result, Throwable err) {}

    // go: object.TestStringAdd
    @org.junit.jupiter.api.Order(78)
    @Test
    void TestStringAdd() {
        List<string_Case> tests = List.of(
            new string_Case(new RubyObject[] {str(" bar")}, str("foo bar"), null),
            new string_Case(
                new RubyObject[] {integer(3)},
                null,
                ObjectPackage.newImplicitConversionTypeError(new String_(), new Integer_())));

        for (string_Case testCase : tests) {
            callContext_ context = callContext(null, null, str("foo"));

            Result r = call(() -> ObjectPackage.stringAdd(context, testCase.arguments()));

            checkError(r.err(), testCase.err());

            checkResult(r.result(), testCase.result());
        }
    }

    // ---- symbol_test.go ----

    // go: object.TestSymbol_hashKey
    @org.junit.jupiter.api.Order(79)
    @Test
    void TestSymbol_hashKey() {
        Symbol hello1 = sym("Hello World");
        Symbol hello2 = sym("Hello World");
        Symbol diff1 = sym("My name is johnny");
        Symbol diff2 = sym("My name is johnny");

        assertEquals(hello1.hashKey(), hello2.hashKey(), "strings with same content have different hash keys");

        assertEquals(diff1.hashKey(), diff2.hashKey(), "strings with same content have different hash keys");

        assertNotEquals(hello1.hashKey(), diff1.hashKey(), "strings with different content have same hash keys");
    }

    // go: object.TestSymbolToS
    @org.junit.jupiter.api.Order(80)
    @Test
    void TestSymbolToS() {
        callContext_ context = callContext(null, null, sym("foo"));

        Result r = call(() -> ObjectPackage.symbolToS(context));

        checkError(r.err(), null);

        String_ expected = str("foo");

        checkResult(r.result(), expected);
    }

    // ---- integer_test.go ----

    private record int_Case(RubyObject[] arguments, RubyObject result, Throwable err) {}

    private static RubyObject[] int_args(RubyObject... a) {
        return a;
    }

    private static void int_run(MethodFunc fn, long receiver, List<int_Case> tests) {
        for (int_Case testCase : tests) {
            callContext_ context = callContext(null, null, ObjectPackage.newInteger(receiver));

            Result r = call(() -> fn.invoke(context, testCase.arguments()));

            checkError(r.err(), testCase.err());

            checkResult(r.result(), testCase.result());
        }
    }

    // go: object.TestInteger_hashKey
    @org.junit.jupiter.api.Order(39)
    @Test
    void TestInteger_hashKey() {
        Integer_ hello1 = integer(1);
        Integer_ hello2 = integer(1);
        Integer_ diff1 = integer(3);
        Integer_ diff2 = integer(3);

        if (!hello1.hashKey().equals(hello2.hashKey())) {
            fail("strings with same content have different hash keys");
        }

        if (!diff1.hashKey().equals(diff2.hashKey())) {
            fail("strings with same content have different hash keys");
        }

        if (hello1.hashKey().equals(diff1.hashKey())) {
            fail("strings with different content have same hash keys");
        }
    }

    // go: object.TestIntegerDiv
    @org.junit.jupiter.api.Order(40)
    @Test
    void TestIntegerDiv() {
        List<int_Case> tests = List.of(
            new int_Case(int_args(ObjectPackage.newInteger(2)), ObjectPackage.newInteger(2), null),
            new int_Case(int_args(str("")), null, ObjectPackage.newCoercionTypeError(str(""), integer(0))),
            new int_Case(int_args(ObjectPackage.newInteger(0)), null, ObjectPackage.newZeroDivisionError()));
        int_run(ObjectPackage::integerDiv, 4, tests);
    }

    // go: object.TestIntegerMul
    @org.junit.jupiter.api.Order(41)
    @Test
    void TestIntegerMul() {
        List<int_Case> tests = List.of(
            new int_Case(int_args(ObjectPackage.newInteger(2)), ObjectPackage.newInteger(8), null),
            new int_Case(int_args(str("")), null, ObjectPackage.newCoercionTypeError(str(""), integer(0))));
        int_run(ObjectPackage::integerMul, 4, tests);
    }

    // go: object.TestIntegerAdd
    @org.junit.jupiter.api.Order(42)
    @Test
    void TestIntegerAdd() {
        List<int_Case> tests = List.of(
            new int_Case(int_args(ObjectPackage.newInteger(2)), ObjectPackage.newInteger(4), null),
            new int_Case(int_args(str("")), null, ObjectPackage.newCoercionTypeError(str(""), integer(0))));
        int_run(ObjectPackage::integerAdd, 2, tests);
    }

    // go: object.TestIntegerSub
    @org.junit.jupiter.api.Order(43)
    @Test
    void TestIntegerSub() {
        List<int_Case> tests = List.of(
            new int_Case(int_args(ObjectPackage.newInteger(3)), ObjectPackage.newInteger(1), null),
            new int_Case(int_args(str("")), null, ObjectPackage.newCoercionTypeError(str(""), integer(0))));
        int_run(ObjectPackage::integerSub, 4, tests);
    }

    // go: object.TestIntegerModulo
    @org.junit.jupiter.api.Order(44)
    @Test
    void TestIntegerModulo() {
        List<int_Case> tests = List.of(
            new int_Case(int_args(ObjectPackage.newInteger(3)), ObjectPackage.newInteger(1), null),
            new int_Case(int_args(str("")), null, ObjectPackage.newCoercionTypeError(str(""), integer(0))));
        int_run(ObjectPackage::integerModulo, 4, tests);
    }

    // go: object.TestIntegerLt
    @org.junit.jupiter.api.Order(45)
    @Test
    void TestIntegerLt() {
        List<int_Case> tests = List.of(
            new int_Case(int_args(ObjectPackage.newInteger(6)), ObjectPackage.TRUE, null),
            new int_Case(int_args(ObjectPackage.newInteger(2)), ObjectPackage.FALSE, null),
            new int_Case(int_args(str("")), null,
                ObjectPackage.newArgumentError("comparison of Integer with String failed")));
        int_run(ObjectPackage::integerLt, 4, tests);
    }

    // go: object.TestIntegerGt
    @org.junit.jupiter.api.Order(46)
    @Test
    void TestIntegerGt() {
        List<int_Case> tests = List.of(
            new int_Case(int_args(ObjectPackage.newInteger(6)), ObjectPackage.FALSE, null),
            new int_Case(int_args(ObjectPackage.newInteger(2)), ObjectPackage.TRUE, null),
            new int_Case(int_args(str("")), null,
                ObjectPackage.newArgumentError("comparison of Integer with String failed")));
        int_run(ObjectPackage::integerGt, 4, tests);
    }

    // go: object.TestIntegerEq
    @org.junit.jupiter.api.Order(47)
    @Test
    void TestIntegerEq() {
        List<int_Case> tests = List.of(
            new int_Case(int_args(ObjectPackage.newInteger(6)), ObjectPackage.FALSE, null),
            new int_Case(int_args(ObjectPackage.newInteger(4)), ObjectPackage.TRUE, null),
            new int_Case(int_args(str("")), null,
                ObjectPackage.newArgumentError("comparison of Integer with String failed")));
        int_run(ObjectPackage::integerEq, 4, tests);
    }

    // go: object.TestIntegerNeq
    @org.junit.jupiter.api.Order(48)
    @Test
    void TestIntegerNeq() {
        List<int_Case> tests = List.of(
            new int_Case(int_args(ObjectPackage.newInteger(6)), ObjectPackage.TRUE, null),
            new int_Case(int_args(ObjectPackage.newInteger(4)), ObjectPackage.FALSE, null),
            new int_Case(int_args(str("")), null,
                ObjectPackage.newArgumentError("comparison of Integer with String failed")));
        int_run(ObjectPackage::integerNeq, 4, tests);
    }

    // go: object.TestIntegerGte
    @org.junit.jupiter.api.Order(49)
    @Test
    void TestIntegerGte() {
        List<int_Case> tests = List.of(
            new int_Case(int_args(ObjectPackage.newInteger(6)), ObjectPackage.FALSE, null),
            new int_Case(int_args(ObjectPackage.newInteger(4)), ObjectPackage.TRUE, null),
            new int_Case(int_args(ObjectPackage.newInteger(2)), ObjectPackage.TRUE, null),
            new int_Case(int_args(str("")), null,
                ObjectPackage.newArgumentError("comparison of Integer with String failed")));
        int_run(ObjectPackage::integerGte, 4, tests);
    }

    // go: object.TestIntegerLte
    @org.junit.jupiter.api.Order(50)
    @Test
    void TestIntegerLte() {
        List<int_Case> tests = List.of(
            new int_Case(int_args(ObjectPackage.newInteger(6)), ObjectPackage.TRUE, null),
            new int_Case(int_args(ObjectPackage.newInteger(4)), ObjectPackage.TRUE, null),
            new int_Case(int_args(ObjectPackage.newInteger(2)), ObjectPackage.FALSE, null),
            new int_Case(int_args(str("")), null,
                ObjectPackage.newArgumentError("comparison of Integer with String failed")));
        int_run(ObjectPackage::integerLte, 4, tests);
    }

    // go: object.TestIntegerSpaceship
    @org.junit.jupiter.api.Order(51)
    @Test
    void TestIntegerSpaceship() {
        List<int_Case> tests = List.of(
            new int_Case(int_args(ObjectPackage.newInteger(6)), integer(-1), null),
            new int_Case(int_args(ObjectPackage.newInteger(4)), integer(0), null),
            new int_Case(int_args(ObjectPackage.newInteger(2)), integer(1), null),
            new int_Case(int_args(str("")), ObjectPackage.NIL, null));
        int_run(ObjectPackage::integerSpaceship, 4, tests);
    }

    // ---- environment_test.go ----

    private static environment_ env_new(Map<String, RubyObject> store, Environment outer) {
        environment_ e = new environment_();
        e.store = store;
        e.outer = outer;
        return e;
    }

    private static Map<String, RubyObject> env_map(Object... kv) {
        Map<String, RubyObject> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], (RubyObject) kv[i + 1]);
        }
        return m;
    }

    private static localVariableGuard env_guard(Environment embedded, environment_ localVariables) {
        localVariableGuard g = new localVariableGuard();
        g.environment = embedded;
        g.localVariables = localVariables;
        return g;
    }

    // go: object.TestEnvStat
    @org.junit.jupiter.api.Order(19)
    @TestFactory
    Stream<DynamicTest> TestEnvStat() {
        return Stream.of(
            dynamicTest("top level env", () -> {
                Integer_ obj = integer(42);

                environment_ env = env_new(env_map("foo", obj), null);

                Optional<EnvEntryInfo> info = ObjectPackage.envStat(env, obj);

                assertTrue(info.isPresent(), "Expected obj to be found in env");

                String expectedName = "foo";
                Environment expectedEnv = env;

                assertEquals(expectedName, info.get().name());
                assertSame(expectedEnv, info.get().env());
            }),
            dynamicTest("two level nested", () -> {
                Integer_ obj = integer(42);

                environment_ root = env_new(env_map("foo", obj), null);
                environment_ outer = env_new(env_map(), root);
                environment_ env = env_new(env_map(), outer);

                Optional<EnvEntryInfo> info = ObjectPackage.envStat(env, obj);

                assertTrue(info.isPresent(), "Expected obj to be found in env");

                String expectedName = "foo";
                Environment expectedEnv = root;

                assertEquals(expectedName, info.get().name());
                assertSame(expectedEnv, info.get().env());
            }),
            dynamicTest("two level nested same value with different keys", () -> {
                Integer_ obj = integer(42);

                environment_ root = env_new(env_map("foo", obj), null);
                environment_ outer = env_new(env_map("bar", obj), root);
                environment_ env = env_new(env_map(), outer);

                Optional<EnvEntryInfo> info = ObjectPackage.envStat(env, obj);

                assertTrue(info.isPresent(), "Expected obj to be found in env");

                String expectedName = "bar";
                Environment expectedEnv = outer;

                assertEquals(expectedName, info.get().name());
                assertSame(expectedEnv, info.get().env());
            }),
            dynamicTest("two level nested overshadowed key", () -> {
                Integer_ obj = integer(42);

                environment_ root = env_new(env_map("foo", obj), null);
                environment_ outer = env_new(env_map("foo", ObjectPackage.TRUE), root);
                environment_ env = env_new(env_map(), outer);

                Optional<EnvEntryInfo> info = ObjectPackage.envStat(env, obj);

                assertTrue(info.isPresent(), "Expected obj to be found in env");

                String expectedName = "foo";
                Environment expectedEnv = root;

                assertEquals(expectedName, info.get().name());
                assertSame(expectedEnv, info.get().env());
            }),
            dynamicTest("two level nested not found", () -> {
                Integer_ obj = integer(42);

                environment_ root = env_new(env_map("foo", ObjectPackage.FALSE), null);
                environment_ outer = env_new(env_map("bar", ObjectPackage.TRUE), root);
                environment_ env = env_new(env_map(), outer);

                Optional<EnvEntryInfo> info = ObjectPackage.envStat(env, obj);

                assertTrue(info.isEmpty(), "Expected obj not to be found in env");
            }));
    }

    // go: object.TestEnvironmentSet
    @org.junit.jupiter.api.Order(20)
    @Test
    void TestEnvironmentSet() {
        environment_ env = env_new(env_map(), null);

        env.set("foo", ObjectPackage.NIL);

        assertTrue(env.store.containsKey("foo"), "Expected store to contain 'foo'");
        RubyObject val = env.store.get("foo");

        assertSame(ObjectPackage.NIL, val, "Expected value to equal NIL");
    }

    // go: object.TestEnvironmentSetGlobal
    @org.junit.jupiter.api.Order(21)
    @TestFactory
    Stream<DynamicTest> TestEnvironmentSetGlobal() {
        return Stream.of(
            dynamicTest("toplevel env", () -> {
                environment_ env = env_new(env_map(), null);

                env.setGlobal("$foo", ObjectPackage.NIL);

                assertTrue(env.store.containsKey("$foo"), "Expected store to contain '$foo'");
                RubyObject val = env.store.get("$foo");

                assertSame(ObjectPackage.NIL, val, "Expected value to equal NIL");
            }),
            dynamicTest("inner env one level", () -> {
                environment_ outer = env_new(env_map(), null);
                environment_ env = env_new(env_map(), outer);

                env.setGlobal("$foo", ObjectPackage.NIL);

                assertFalse(env.store.containsKey("$foo"), "Expected env store to not contain '$foo'");

                assertTrue(outer.store.containsKey("$foo"), "Expected outer store to contain '$foo'");
                RubyObject val = outer.store.get("$foo");

                assertSame(ObjectPackage.NIL, val, "Expected value to equal NIL");
            }),
            dynamicTest("inner env two level", () -> {
                environment_ root = env_new(env_map(), null);
                environment_ outer = env_new(env_map(), root);
                environment_ env = env_new(env_map(), outer);

                env.setGlobal("$foo", ObjectPackage.NIL);

                assertFalse(env.store.containsKey("$foo"), "Expected env store to not contain '$foo'");

                assertFalse(outer.store.containsKey("$foo"), "Expected outer store to not contain '$foo'");

                assertTrue(root.store.containsKey("$foo"), "Expected root store to contain '$foo'");
                RubyObject val = root.store.get("$foo");

                assertSame(ObjectPackage.NIL, val, "Expected value to equal NIL");
            }));
    }

    // go: object.TestEnvironmentGet
    @org.junit.jupiter.api.Order(22)
    @TestFactory
    Stream<DynamicTest> TestEnvironmentGet() {
        return Stream.of(
            dynamicTest("toplevel env", () -> {
                environment_ env = env_new(env_map("foo", ObjectPackage.TRUE), null);

                Optional<RubyObject> val = env.get("foo");
                assertTrue(val.isPresent(), "Expected store to contain 'foo'");

                assertSame(ObjectPackage.TRUE, val.get(), "Expected value to equal TRUE");
            }),
            dynamicTest("inner env one level", () -> {
                environment_ outer = env_new(env_map("foo", ObjectPackage.TRUE), null);
                environment_ env = env_new(env_map(), outer);

                Optional<RubyObject> val = env.get("foo");
                assertTrue(val.isPresent(), "Expected store to contain 'foo'");

                assertSame(ObjectPackage.TRUE, val.get(), "Expected value to equal TRUE");
            }),
            dynamicTest("inner env two level", () -> {
                environment_ root = env_new(env_map("foo", ObjectPackage.TRUE), null);
                environment_ outer = env_new(env_map(), root);
                environment_ env = env_new(env_map(), outer);

                Optional<RubyObject> val = env.get("foo");
                assertTrue(val.isPresent(), "Expected store to contain 'foo'");

                assertSame(ObjectPackage.TRUE, val.get(), "Expected value to equal TRUE");
            }),
            dynamicTest("inner env two level overridden key", () -> {
                environment_ root = env_new(env_map("foo", ObjectPackage.FALSE), null);
                environment_ outer = env_new(env_map("foo", ObjectPackage.TRUE), root);
                environment_ env = env_new(env_map(), outer);

                Optional<RubyObject> val = env.get("foo");
                assertTrue(val.isPresent(), "Expected store to contain 'foo'");

                assertSame(ObjectPackage.TRUE, val.get(), "Expected value to equal TRUE");
            }));
    }

    // go: object.TestWithScopedLocalVariables
    @org.junit.jupiter.api.Order(23)
    @Test
    void TestWithScopedLocalVariables() {
        environment_ env = env_new(env_map("foo", ObjectPackage.TRUE, "Bar", ObjectPackage.TRUE), null);

        Environment scopedEnv = ObjectPackage.withScopedLocalVariables(env);

        localVariableGuard localVarsGuard = assertInstanceOf(localVariableGuard.class, scopedEnv);

        assertDeepEqual(env, localVarsGuard.environment);

        environment_ expected = env_new(env_map(), null);

        assertDeepEqual(expected, localVarsGuard.localVariables);
    }

    // go: object.Test_localVariableGuardSet
    @org.junit.jupiter.api.Order(24)
    @TestFactory
    Stream<DynamicTest> Test_localVariableGuardSet() {
        localVariableGuard env = env_guard(env_new(env_map(), null), env_new(env_map(), null));

        return Stream.of(
            dynamicTest("local variables", () -> {
                env.set("foo", ObjectPackage.TRUE);

                assertTrue(env.environment.get("foo").isEmpty(), "Expected embedded env not to contain 'foo'");

                assertTrue(env.localVariables.get("foo").isPresent(), "Expected localVariables env to contain 'foo'");
            }),
            dynamicTest("instance variables", () -> {
                env.set("@foo", ObjectPackage.TRUE);

                assertTrue(env.environment.get("@foo").isPresent(), "Expected embedded env to contain '@foo'");

                assertTrue(env.localVariables.get("@foo").isEmpty(),
                    "Expected localVariables env not to contain '@foo'");
            }),
            dynamicTest("constants", () -> {
                env.set("Foo", ObjectPackage.TRUE);

                assertTrue(env.environment.get("Foo").isPresent(), "Expected embedded env to contain 'Foo'");

                assertTrue(env.localVariables.get("Foo").isEmpty(),
                    "Expected localVariables env not to contain 'Foo'");
            }));
    }

    // go: object.Test_localVariableGuardGet
    @org.junit.jupiter.api.Order(25)
    @TestFactory
    Stream<DynamicTest> Test_localVariableGuardGet() {
        environment_ embeddedEnv = env_new(env_map(
            "self", ObjectPackage.TRUE,
            "foo", ObjectPackage.TRUE,
            "qux", ObjectPackage.TRUE,
            "Foo", ObjectPackage.TRUE,
            "Qux", ObjectPackage.TRUE,
            "@foo", ObjectPackage.TRUE), null);
        localVariableGuard env = env_guard(embeddedEnv,
            env_new(env_map("foo", ObjectPackage.FALSE, "bar", ObjectPackage.TRUE), null));

        return Stream.of(
            dynamicTest("constants", () -> {
                Optional<RubyObject> val = env.get("Foo");
                assertTrue(val.isPresent(), "Expected env to contain 'Foo'");

                checkResult(ObjectPackage.TRUE, val.get());
            }),
            dynamicTest("instance variables", () -> {
                Optional<RubyObject> val = env.get("@foo");
                assertTrue(val.isPresent(), "Expected env to contain '@foo'");

                checkResult(ObjectPackage.TRUE, val.get());
            }),
            dynamicTest("self", () -> {
                Optional<RubyObject> self = env.get("self");
                assertTrue(self.isPresent(), "Expected env to contain 'self'");

                checkResult(ObjectPackage.TRUE, self.get());
            }),
            dynamicTest("local variables", () -> {
                Optional<RubyObject> val = env.get("foo");
                assertTrue(val.isPresent(), "Expected env to contain 'foo'");

                checkResult(ObjectPackage.FALSE, val.get());

                assertTrue(env.get("bar").isPresent(), "Expected env to contain 'bar'");

                assertTrue(env.get("qux").isEmpty(), "Expected env not to contain 'qux'");
            }));
    }

    // go: object.Test_localVariableGuardGetAll
    @org.junit.jupiter.api.Order(26)
    @Test
    void Test_localVariableGuardGetAll() {
        environment_ embeddedEnv = env_new(env_map(
            "foo", ObjectPackage.TRUE,
            "qux", ObjectPackage.TRUE,
            "Foo", ObjectPackage.TRUE,
            "Qux", ObjectPackage.TRUE,
            "@foo", ObjectPackage.TRUE), null);
        localVariableGuard env = env_guard(embeddedEnv,
            env_new(env_map("foo", ObjectPackage.FALSE, "bar", ObjectPackage.TRUE), null));

        Map<String, RubyObject> result = env.getAll();

        Map<String, RubyObject> expected = env_map(
            "foo", ObjectPackage.FALSE,
            "bar", ObjectPackage.TRUE,
            "qux", ObjectPackage.TRUE,
            "Foo", ObjectPackage.TRUE,
            "Qux", ObjectPackage.TRUE,
            "@foo", ObjectPackage.TRUE);

        assertDeepEqual(expected, result);
    }

    // go: object.Test_localVariableGuardUnset
    @org.junit.jupiter.api.Order(27)
    @TestFactory
    Stream<DynamicTest> Test_localVariableGuardUnset() {
        environment_ embeddedEnv = env_new(env_map(
            "foo", ObjectPackage.TRUE,
            "qux", ObjectPackage.TRUE,
            "Foo", ObjectPackage.TRUE,
            "Qux", ObjectPackage.TRUE,
            "@foo", ObjectPackage.TRUE), null);
        localVariableGuard env = env_guard(embeddedEnv,
            env_new(env_map("foo", ObjectPackage.FALSE, "bar", ObjectPackage.TRUE), null));

        return Stream.of(
            dynamicTest("constants", () -> {
                env.unset("Foo");

                assertTrue(env.get("Foo").isEmpty(), "Expected env not to contain 'Foo'");
            }),
            dynamicTest("instance variables", () -> {
                env.unset("@foo");

                assertTrue(env.get("@foo").isEmpty(), "Expected env not to contain '@foo'");
            }),
            dynamicTest("local variables", () -> {
                env.unset("foo");

                assertTrue(env.get("foo").isEmpty(), "Expected env not to contain 'foo'");

                assertTrue(env.environment.get("foo").isPresent(), "Expected embedded env to contain 'foo'");

                env.unset("bar");

                assertTrue(env.get("bar").isEmpty(), "Expected env not to contain 'bar'");

                env.unset("qux");

                assertTrue(env.get("qux").isEmpty(), "Expected env not to contain 'qux'");

                assertTrue(env.environment.get("qux").isPresent(), "Expected embedded env to contain 'qux'");
            }));
    }

    // go: object.Test_localVariableGuardClone
    @org.junit.jupiter.api.Order(28)
    @Test
    void Test_localVariableGuardClone() {
        environment_ embeddedEnv = env_new(env_map(
            "foo", ObjectPackage.TRUE,
            "qux", ObjectPackage.TRUE,
            "Foo", ObjectPackage.TRUE,
            "Qux", ObjectPackage.TRUE,
            "@foo", ObjectPackage.TRUE), null);
        localVariableGuard env = env_guard(embeddedEnv,
            env_new(env_map("foo", ObjectPackage.FALSE, "bar", ObjectPackage.TRUE), null));

        Environment result = env.clone();

        Map<String, RubyObject> actual = result.getAll();

        Map<String, RubyObject> expected = env_map(
            "foo", ObjectPackage.FALSE,
            "bar", ObjectPackage.TRUE,
            "qux", ObjectPackage.TRUE,
            "Foo", ObjectPackage.TRUE,
            "Qux", ObjectPackage.TRUE,
            "@foo", ObjectPackage.TRUE);

        assertDeepEqual(expected, actual);
    }

    // ---- introspect_test.go ----

    private static <T> Supplier<T> intro_memo(Supplier<T> s) {
        Object[] holder = new Object[1];
        return () -> {
            if (holder[0] == null) {
                holder[0] = s.get();
            }
            @SuppressWarnings("unchecked")
            T t = (T) holder[0];
            return t;
        };
    }

    private record intro_Case(
            String name, Supplier<RubyClass> class_, int visibility, boolean addSuperclassMethods,
            List<String> expectedMethods) {}

    private static class_ intro_class(Map<String, RubyMethod> methods, RubyClass superClass) {
        class_ c = new class_();
        c.instanceMethods = ObjectPackage.newMethodSet(methods);
        c.superClass = superClass;
        return c;
    }

    // go: object.TestGetMethods
    @org.junit.jupiter.api.Order(52)
    @TestFactory
    Stream<DynamicTest> TestGetMethods() {
        Supplier<Map<String, RubyMethod>> superClassMethods = intro_memo(() -> {
            Map<String, RubyMethod> m = new HashMap<>();
            m.put("super_foo", ObjectPackage.publicMethod(null));
            m.put("super_bar", ObjectPackage.publicMethod(null));
            m.put("protected_super_foo", ObjectPackage.protectedMethod(null));
            m.put("private_super_foo", ObjectPackage.privateMethod(null));
            return m;
        });
        Supplier<Map<String, RubyMethod>> contextMethods = intro_memo(() -> {
            Map<String, RubyMethod> m = new HashMap<>();
            m.put("foo", ObjectPackage.publicMethod(null));
            m.put("bar", ObjectPackage.publicMethod(null));
            m.put("protected_foo", ObjectPackage.protectedMethod(null));
            m.put("private_foo", ObjectPackage.privateMethod(null));
            return m;
        });
        Supplier<RubyClass> classWithoutSuperclass = intro_memo(() -> intro_class(contextMethods.get(), null));
        Supplier<RubyClass> classWithSuperclass = intro_memo(
            () -> intro_class(contextMethods.get(), intro_class(superClassMethods.get(), null)));

        List<intro_Case> tests = List.of(
            new intro_Case("no superclass public methods add super methods", classWithoutSuperclass,
                ObjectPackage.PUBLIC_METHOD, true, List.of(":foo", ":bar")),
            new intro_Case("no superclass public methods add no super methods", classWithoutSuperclass,
                ObjectPackage.PUBLIC_METHOD, false, List.of(":foo", ":bar")),
            new intro_Case("no superclass protected methods add super methods", classWithoutSuperclass,
                ObjectPackage.PROTECTED_METHOD, true, List.of(":protected_foo")),
            new intro_Case("no superclass protected methods add no super methods", classWithoutSuperclass,
                ObjectPackage.PROTECTED_METHOD, false, List.of(":protected_foo")),
            new intro_Case("no superclass private methods add super methods", classWithoutSuperclass,
                ObjectPackage.PRIVATE_METHOD, true, List.of(":private_foo")),
            new intro_Case("no superclass private methods add no super methods", classWithoutSuperclass,
                ObjectPackage.PRIVATE_METHOD, false, List.of(":private_foo")),
            new intro_Case("with superclass public methods add super methods", classWithSuperclass,
                ObjectPackage.PUBLIC_METHOD, true, List.of(":foo", ":bar", ":super_foo", ":super_bar")),
            new intro_Case("with superclass public methods add with super methods", classWithSuperclass,
                ObjectPackage.PUBLIC_METHOD, false, List.of(":foo", ":bar")),
            new intro_Case("with superclass protected methods add super methods", classWithSuperclass,
                ObjectPackage.PROTECTED_METHOD, true, List.of(":protected_foo", ":protected_super_foo")),
            new intro_Case("with superclass protected methods add with super methods", classWithSuperclass,
                ObjectPackage.PROTECTED_METHOD, false, List.of(":protected_foo")),
            new intro_Case("with superclass private methods add super methods", classWithSuperclass,
                ObjectPackage.PRIVATE_METHOD, true, List.of(":private_foo", ":private_super_foo")),
            new intro_Case("with superclass private methods add with super methods", classWithSuperclass,
                ObjectPackage.PRIVATE_METHOD, false, List.of(":private_foo")));

        return tests.stream().map(tt -> dynamicTest(tt.name(), () -> {
            Array result = ObjectPackage.getMethods(tt.class_().get(), tt.visibility(), tt.addSuperclassMethods());

            List<String> methods = null;
            for (int i = 0; i < result.elements.size(); i++) {
                RubyObject elem = result.elements.get(i);
                Symbol sym = assertInstanceOf(Symbol.class, elem,
                    "Expected all elements to be symbols at index " + i);
                if (methods == null) {
                    methods = new ArrayList<>();
                }
                methods.add(sym.inspect());
            }

            int expectedLen = tt.expectedMethods().size();

            assertEquals(expectedLen, result.elements.size(), "Expected " + expectedLen + " items");

            List<String> expectedSorted = new ArrayList<>(tt.expectedMethods());
            java.util.Collections.sort(expectedSorted);
            if (methods != null) {
                java.util.Collections.sort(methods);
            }

            assertEquals(expectedSorted, methods, "Expected methods to equal");
        }));
    }

    // ---- proc_test.go ----

    private static int proc_len(List<?> l) {
        return l == null ? 0 : l.size();
    }

    // go: object.TestExtractBlockFromArgs
    @org.junit.jupiter.api.Order(71)
    @TestFactory
    Stream<DynamicTest> TestExtractBlockFromArgs() {
        return Stream.of(
            dynamicTest("args empty", () -> {
                List<RubyObject> args = new ArrayList<>();

                extractBlockFromArgsResult res = ObjectPackage.extractBlockFromArgs(args);
                Proc block = res.v0();
                List<RubyObject> remaining = res.v1();
                boolean ok = res.v2();

                assertFalse(ok, "Expected no block found");

                assertNull(block, "Expected block to be nil");

                assertEquals(0, proc_len(remaining), "Expected remaining args to have length 0");
            }),
            dynamicTest("args with block only", () -> {
                List<RubyObject> args = new ArrayList<>(List.of(new Proc()));

                extractBlockFromArgsResult res = ObjectPackage.extractBlockFromArgs(args);
                Proc block = res.v0();
                List<RubyObject> remaining = res.v1();
                boolean ok = res.v2();

                assertTrue(ok, "Expected block found");

                assertNotNull(block, "Expected block not to be nil");

                assertEquals(0, proc_len(remaining), "Expected remaining args to have length 0");
            }),
            dynamicTest("args with nil and block", () -> {
                List<RubyObject> args = new ArrayList<>(List.of(ObjectPackage.NIL, new Proc()));

                extractBlockFromArgsResult res = ObjectPackage.extractBlockFromArgs(args);
                Proc block = res.v0();
                List<RubyObject> remaining = res.v1();
                boolean ok = res.v2();

                assertTrue(ok, "Expected block found");

                assertNotNull(block, "Expected block not to be nil");

                assertEquals(1, proc_len(remaining), "Expected remaining args to have length 1");

                List<RubyObject> expected = new ArrayList<>(List.of(ObjectPackage.NIL));

                assertDeepEqual(expected, remaining);
            }),
            dynamicTest("args with nil and block but block not at the end", () -> {
                List<RubyObject> args = new ArrayList<>(List.of(new Proc(), ObjectPackage.NIL));

                extractBlockFromArgsResult res = ObjectPackage.extractBlockFromArgs(args);
                Proc block = res.v0();
                List<RubyObject> remaining = res.v1();
                boolean ok = res.v2();

                assertFalse(ok, "Expected no block found");

                assertNull(block, "Expected block to be nil");

                assertEquals(2, proc_len(remaining), "Expected remaining args to have length 2");

                List<RubyObject> expected = new ArrayList<>(List.of(new Proc(), ObjectPackage.NIL));

                assertDeepEqual(expected, remaining);
            }));
    }

    private static Proc proc_make(boolean argumentCountMandatory) {
        ast.Identifier id = new ast.Identifier();
        id.value = "a";
        ast.FunctionParameter param = new ast.FunctionParameter();
        param.name = id;
        Proc proc = new Proc();
        proc.parameters = new ArrayList<>(List.of(param));
        ast.BlockStatement body = new ast.BlockStatement();
        body.statements = new ArrayList<>();
        proc.body = body;
        proc.env = ObjectPackage.newEnvironment();
        proc.argumentCountMandatory = argumentCountMandatory;
        return proc;
    }

    // go: object.TestProcCall
    @org.junit.jupiter.api.Order(72)
    @TestFactory
    Stream<DynamicTest> TestProcCall() {
        return Stream.of(
            dynamicTest("argument count not mandatory", () -> {
                Proc proc = proc_make(false);
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, env) -> ObjectPackage.TRUE;
                callContext_ context = callContext(ObjectPackage.newEnvironment(), eval, ObjectPackage.NIL);

                Result r = call(() -> proc.call(context));

                checkError(r.err(), null);
            }),
            dynamicTest("argument count mandatory", () -> {
                Proc proc = proc_make(true);
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, env) -> ObjectPackage.TRUE;
                callContext_ context = callContext(ObjectPackage.newEnvironment(), eval, ObjectPackage.NIL);

                Result r = call(() -> proc.call(context));

                Throwable expected = ObjectPackage.newWrongNumberOfArgumentsError(1, 0);

                checkError(r.err(), expected);
            }));
    }

    // ---- kernel_test.go helpers (no Go counterpart) ----

    private static class_ kernel_class(Map<String, RubyMethod> methods, RubyClass superClass) {
        class_ c = new class_();
        c.instanceMethods = ObjectPackage.newMethodSet(methods);
        c.superClass = superClass;
        return c;
    }

    private static testRubyObject kernel_testObject(RubyClassObject class_) {
        testRubyObject o = new testRubyObject();
        o.class_ = class_;
        return o;
    }

    private static Map<String, RubyMethod> kernel_superClassMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("super_foo", ObjectPackage.publicMethod(null));
        m.put("super_bar", ObjectPackage.publicMethod(null));
        m.put("protected_super_foo", ObjectPackage.protectedMethod(null));
        m.put("private_super_foo", ObjectPackage.privateMethod(null));
        return m;
    }

    private static Map<String, RubyMethod> kernel_contextMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("foo", ObjectPackage.publicMethod(null));
        m.put("bar", ObjectPackage.publicMethod(null));
        m.put("protected_foo", ObjectPackage.protectedMethod(null));
        m.put("private_foo", ObjectPackage.privateMethod(null));
        return m;
    }

    /** Shared checks of the kernelMethods subtests: no error, an Array of Symbols with exactly the expected names. */
    private static void kernel_checkMethods(Result r, List<String> expectedMethods) {
        checkError(r.err(), null);

        assertInstanceOf(Array.class, r.result(), "Expected array");
        Array array = (Array) r.result();

        List<String> methods = new ArrayList<>();
        for (int i = 0; i < array.elements.size(); i++) {
            RubyObject elem = array.elements.get(i);
            assertInstanceOf(Symbol.class, elem, "Expected all elements to be symbols at index " + i);
            methods.add(((Symbol) elem).inspect());
        }

        assertEquals(expectedMethods.size(), array.elements.size(), "Expected " + expectedMethods.size() + " items");

        List<String> expected = new ArrayList<>(expectedMethods);
        java.util.Collections.sort(expected);
        java.util.Collections.sort(methods);

        assertEquals(expected, methods);
    }

    /** Go {@code filepath.Abs}. */
    private static String kernel_abs(String path) {
        return java.nio.file.Path.of(path).toAbsolutePath().normalize().toString();
    }

    /** Creates the Go package's {@code fixtures/} directory (relative to the working directory) used by require. */
    private static void kernel_fixtures() {
        try {
            java.nio.file.Files.createDirectories(java.nio.file.Path.of("fixtures"));
            java.nio.file.Files.writeString(java.nio.file.Path.of("fixtures/testfile.rb"), "x = 5\n");
            java.nio.file.Files.writeString(
                java.nio.file.Path.of("fixtures/testfile_constants.rb"), "module A\n\nend\n\nclass B\n\nend\n");
            java.nio.file.Files.writeString(java.nio.file.Path.of("fixtures/testfile_name_error.rb"), "y\n");
            java.nio.file.Files.writeString(
                java.nio.file.Path.of("fixtures/testfile_syntax_error.rb"), "def foo\n  3\n");
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** Go {@code %p} of a pointer. */
    private static String kernel_pointer(Object o) {
        return "0x" + Long.toHexString(System.identityHashCode(o));
    }

    /** Go {@code errors.Cause}. */
    private static Throwable kernel_cause(Throwable e) {
        while (e != null && e.getCause() != null) {
            e = e.getCause();
        }
        return e;
    }

    private static callContext_ kernel_requireContext(Environment env, BiFunction<ast.Node, Environment, RubyObject> eval) {
        return callContext(env, eval, new Object_());
    }

    /** Asserts that env has a global $LOADED_FEATURES array deeply equal to expected. */
    private static void kernel_checkLoadedFeatures(Environment env, Array expected) {
        Optional<RubyObject> loadedFeatures = env.get("$LOADED_FEATURES");
        assertTrue(loadedFeatures.isPresent(), "Expected env to contain global $LOADED_FEATURES");
        assertInstanceOf(Array.class, loadedFeatures.get(), "Expected $LOADED_FEATURES to be an Array");
        Array arr = (Array) loadedFeatures.get();
        if (!deepEqual(expected, arr)) {
            fail("Expected $LOADED_FEATURES to equal\n" + expected.inspect() + "\n\tgot\n" + arr.inspect());
        }
    }

    /** The eval func of the Go tests "env side effects constants" (withClasses) and "… local variables". */
    private static RubyObject kernel_eval(ast.Node node, Environment env, boolean withClasses) {
        if (node instanceof ast.Program program) {
            RubyObject result = null;
            for (ast.Statement statement : program.statements) {
                result = kernel_eval(statement, env, withClasses);
            }
            return result;
        } else if (withClasses && node instanceof ast.ModuleExpression moduleExpr) {
            Optional<RubyObject> found = env.get(moduleExpr.name.value);
            RubyObject module = found.isPresent() ? found.get() : ObjectPackage.newModule(moduleExpr.name.value, env);
            Environment moduleEnv = (Environment) module;
            Self newSelf = new Self();
            newSelf.rubyObject = module;
            newSelf.name = moduleExpr.name.value;
            moduleEnv.set("self", newSelf);
            Optional<RubyObject> selfObject = moduleEnv.get("self");
            Self self = (Self) selfObject.get();
            env.set(moduleExpr.name.value, self.rubyObject);
            return module;
        } else if (withClasses && node instanceof ast.ClassExpression classExpr) {
            String superClassName = "Object";
            if (classExpr.superClass != null) {
                superClassName = classExpr.superClass.value;
            }
            Optional<RubyObject> superClass = env.get(superClassName);
            if (superClass.isEmpty()) {
                throw new RuntimeException(
                    "eval class superclass", ObjectPackage.newUninitializedConstantNameError(superClassName));
            }
            Optional<RubyObject> found = env.get(classExpr.name.value);
            RubyObject class_ = found.isPresent()
                ? found.get()
                : ObjectPackage.newClass(classExpr.name.value, (RubyClassObject) superClass.get(), env);
            Environment classEnv = (Environment) class_;
            Self newSelf = new Self();
            newSelf.rubyObject = class_;
            newSelf.name = classExpr.name.value;
            classEnv.set("self", newSelf);
            Optional<RubyObject> selfObject = classEnv.get("self");
            Self self = (Self) selfObject.get();
            env.set(classExpr.name.value, self.rubyObject);
            return class_;
        } else if (node instanceof ast.ExpressionStatement exprStmt) {
            return kernel_eval(exprStmt.expression, env, withClasses);
        } else if (node instanceof ast.Assignment assignment) {
            RubyObject val = kernel_eval(assignment.right, env, withClasses);
            env.set(assignment.string(), val);
            return val;
        }
        return ObjectPackage.TRUE;
    }

    private static StandardError kernel_standardError(String message) {
        StandardError e = new StandardError();
        e.message = message;
        return e;
    }

    // ---- tests ----

    // go: object.TestKernelMethods
    @org.junit.jupiter.api.Order(53)
    @TestFactory
    Stream<DynamicTest> TestKernelMethods() {
        return Stream.of(
            dynamicTest("without superclass", () -> {
                Map<String, RubyMethod> contextMethods = kernel_contextMethods();
                callContext_ context = callContext(null, null,
                    kernel_testObject(kernel_class(contextMethods, null)));

                Result r = call(() -> ObjectPackage.kernelPublicMethods(context));

                kernel_checkMethods(r, new ArrayList<>(List.of(":foo", ":bar")));
            }),
            dynamicTest("with superclass", () -> {
                Map<String, RubyMethod> superClassMethods = kernel_superClassMethods();
                Map<String, RubyMethod> contextMethods = kernel_contextMethods();
                callContext_ context = callContext(null, null,
                    kernel_testObject(kernel_class(contextMethods, kernel_class(superClassMethods, null))));

                Result r = call(() -> ObjectPackage.kernelMethods(context));

                kernel_checkMethods(r, new ArrayList<>(List.of(
                    ":foo", ":bar", ":super_foo", ":super_bar", ":protected_foo", ":protected_super_foo")));
            }),
            dynamicTest("with superclass but show singleton methods", () -> {
                Map<String, RubyMethod> superClassMethods = kernel_superClassMethods();
                Map<String, RubyMethod> contextMethods = kernel_contextMethods();
                class_ class_ = kernel_class(contextMethods, kernel_class(superClassMethods, null));
                Map<String, RubyMethod> singletonMethods = new HashMap<>();
                singletonMethods.put("public_singleton_method", ObjectPackage.publicMethod(null));
                singletonMethods.put("protected_singleton_method", ObjectPackage.protectedMethod(null));
                singletonMethods.put("private_singleton_method", ObjectPackage.privateMethod(null));
                extendedObject ext = new extendedObject();
                ext.rubyObject = kernel_testObject(class_);
                ext.class_ = ObjectPackage.newEigenclass(class_, singletonMethods);
                callContext_ context = callContext(null, null, ext);

                Result r = call(() -> ObjectPackage.kernelMethods(context, ObjectPackage.FALSE));

                kernel_checkMethods(r, new ArrayList<>(List.of(":public_singleton_method", ":protected_singleton_method")));
            }),
            dynamicTest("with superclass and show regular methods", () -> {
                Map<String, RubyMethod> superClassMethods = kernel_superClassMethods();
                Map<String, RubyMethod> contextMethods = kernel_contextMethods();
                callContext_ context = callContext(null, null,
                    kernel_testObject(kernel_class(contextMethods, kernel_class(superClassMethods, null))));

                Result r = call(() -> ObjectPackage.kernelMethods(context, ObjectPackage.TRUE));

                kernel_checkMethods(r, new ArrayList<>(List.of(
                    ":foo", ":bar", ":protected_foo", ":super_foo", ":super_bar", ":protected_super_foo")));
            }));
    }

    // go: object.TestKernelIsNil
    @org.junit.jupiter.api.Order(54)
    @Test
    void TestKernelIsNil() {
        callContext_ context = callContext(null, null, ObjectPackage.TRUE);
        Result r = call(() -> ObjectPackage.kernelIsNil(context));

        checkError(r.err(), null);

        assertInstanceOf(Boolean_.class, r.result(), "Expected Boolean");
        Boolean_ boolean_ = (Boolean_) r.result();

        assertFalse(boolean_.value, "Expected false, got true");
    }

    // go: object.TestKernelClass
    @org.junit.jupiter.api.Order(55)
    @TestFactory
    Stream<DynamicTest> TestKernelClass() {
        return Stream.of(
            dynamicTest("regular object", () -> {
                callContext_ context = callContext(null, null, integer(1));

                Result r = call(() -> ObjectPackage.kernelClass(context));

                checkError(r.err(), null);

                assertInstanceOf(class_.class, r.result(), "Expected Class");

                RubyObject expected = ObjectPackage.integerClass;

                if (!deepEqual(expected, r.result())) {
                    fail("Expected class to equal " + expected + ", got " + r.result());
                }
            }),
            dynamicTest("class object", () -> {
                callContext_ context = callContext(null, null, ObjectPackage.stringClass);

                Result r = call(() -> ObjectPackage.kernelClass(context));

                checkError(r.err(), null);

                RubyObject expected = ObjectPackage.classClass;

                if (!deepEqual(expected, r.result())) {
                    fail("Expected class to equal\n" + expected + "\n\tgot\n" + r.result());
                }
            }),
            dynamicTest("class class", () -> {
                callContext_ context = callContext(null, null, ObjectPackage.classClass);

                Result r = call(() -> ObjectPackage.kernelClass(context));

                checkError(r.err(), null);

                RubyObject expected = ObjectPackage.classClass;

                if (!deepEqual(expected, r.result())) {
                    fail("Expected class to equal " + expected + ", got " + r.result());
                }
            }));
    }

    // go: object.TestKernelRequire
    @org.junit.jupiter.api.Order(56)
    @TestFactory
    Stream<DynamicTest> TestKernelRequire() {
        return Stream.of(
            dynamicTest("wiring together", () -> {
                kernel_fixtures();
                int[] evalCallCount = {0};
                ast.Node[] evalCallASTNode = {null};
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, env) -> {
                    evalCallCount[0]++;
                    evalCallASTNode[0] = node;
                    return ObjectPackage.TRUE;
                };

                callContext_ context = callContext(ObjectPackage.newEnvironment(), eval, new Object_());
                String_ name = str("./fixtures/testfile.rb");

                Result r = call(() -> ObjectPackage.kernelRequire(context, name));

                assertNull(r.err(), () -> "expected no error, got " + r.err());

                assertInstanceOf(Boolean_.class, r.result(), "Expected Boolean");
                Boolean_ boolean_ = (Boolean_) r.result();

                assertSame(ObjectPackage.TRUE, boolean_, "Expected return to equal TRUE, got FALSE");

                assertEquals(1, evalCallCount[0], "Expected context.Eval to be called once");

                String expectedASTNodeString = "x = 5";
                String actualASTNodeString = evalCallASTNode[0].string();
                assertEquals(expectedASTNodeString, actualASTNodeString);
            }),
            dynamicTest("env side effects no $LOADED_FEATURES", () -> {
                kernel_fixtures();
                Environment env = ObjectPackage.newEnvironment();
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, e) -> ObjectPackage.TRUE;

                callContext_ context = kernel_requireContext(env, eval);
                String_ name = str("./fixtures/testfile.rb");

                ObjectPackage.kernelRequire(context, name);

                kernel_checkLoadedFeatures(env, ObjectPackage.newArray(str(kernel_abs("./fixtures/testfile.rb"))));
            }),
            dynamicTest("env side effects missing suffix", () -> {
                kernel_fixtures();
                Environment env = ObjectPackage.newEnvironment();
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, e) -> ObjectPackage.TRUE;

                callContext_ context = kernel_requireContext(env, eval);
                String_ name = str("./fixtures/testfile");

                ObjectPackage.kernelRequire(context, name);

                kernel_checkLoadedFeatures(env, ObjectPackage.newArray(str(kernel_abs("./fixtures/testfile.rb"))));
            }),
            dynamicTest("env side effects $LOADED_FEATURES exist", () -> {
                kernel_fixtures();
                Environment env = ObjectPackage.newEnvironment();
                env.setGlobal("$LOADED_FEATURES", ObjectPackage.newArray(str("foo")));
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, e) -> ObjectPackage.TRUE;

                callContext_ context = kernel_requireContext(env, eval);
                String_ name = str("./fixtures/testfile");

                ObjectPackage.kernelRequire(context, name);

                kernel_checkLoadedFeatures(env,
                    ObjectPackage.newArray(str("foo"), str(kernel_abs("./fixtures/testfile.rb"))));
            }),
            dynamicTest("env side effects constants", () -> {
                kernel_fixtures();
                Environment env = ObjectPackage.newMainEnvironment();
                // Go: a bit messy to duplicate the code from the evaluator.
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, e) -> kernel_eval(node, e, true);

                callContext_ context = kernel_requireContext(env, eval);
                String_ name = str("./fixtures/testfile_constants.rb");

                ObjectPackage.kernelRequire(context, name);

                Optional<RubyObject> module = env.get("A");
                assertTrue(module.isPresent(), "Expected env to contain object for 'A'");

                assertInstanceOf(Module_.class, module.get(), "Expected env value 'A' to be a Module");

                Optional<RubyObject> cl = env.get("B");
                assertTrue(cl.isPresent(), "Expected env to contain object for 'B'");

                assertInstanceOf(class_.class, cl.get(), "Expected env value 'B' to be a class");
            }),
            dynamicTest("env side effects local variables", () -> {
                kernel_fixtures();
                Environment env = ObjectPackage.newEnvironment();
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, e) -> kernel_eval(node, e, false);

                callContext_ context = kernel_requireContext(env, eval);
                String_ name = str("./fixtures/testfile");

                ObjectPackage.kernelRequire(context, name);

                Optional<RubyObject> x = env.get("x");

                assertTrue(x.isEmpty(), "Expected local variable not to leak over require");
            }),
            dynamicTest("file does not exist", () -> {
                kernel_fixtures();
                Environment env = ObjectPackage.newEnvironment();
                env.setGlobal("$:", ObjectPackage.newArray());
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, e) -> ObjectPackage.TRUE;

                callContext_ context = kernel_requireContext(env, eval);
                String_ name = str("file/not/exist");

                Result r = call(() -> ObjectPackage.kernelRequire(context, name));
                assertNotNull(r.err(), "Expected error not to be nil");

                Throwable expectedErr = ObjectPackage.newNoSuchFileLoadError("file/not/exist");
                if (!deepEqual(expectedErr, r.err())) {
                    fail("Expected error to equal " + expectedErr + ", got " + r.err());
                }

                kernel_checkLoadedFeatures(env, ObjectPackage.newArray());
            }),
            dynamicTest("syntax error", () -> {
                kernel_fixtures();
                Environment env = ObjectPackage.newEnvironment();
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, e) -> ObjectPackage.TRUE;

                callContext_ context = kernel_requireContext(env, eval);
                String_ name = str("./fixtures/testfile_syntax_error.rb");

                Result r = call(() -> ObjectPackage.kernelRequire(context, name));
                assertNotNull(r.err(), "Expected error not to be nil");

                assertInstanceOf(SyntaxError.class, r.err(), () -> "Expected syntax error, got " + r.err());
                SyntaxError syntaxErr = (SyntaxError) r.err();
                Throwable underlyingErr = syntaxErr.underlyingError();
                assertTrue(parser.ParserPackage.isEOFError(underlyingErr), () -> "Expected EOF error, got:\n" + underlyingErr);

                kernel_checkLoadedFeatures(env, ObjectPackage.newArray());
            }),
            dynamicTest("thrown error", () -> {
                kernel_fixtures();
                Environment env = ObjectPackage.newEnvironment();
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, e) -> {
                    throw ObjectPackage.newException("something went wrong");
                };

                callContext_ context = kernel_requireContext(env, eval);
                String_ name = str("./fixtures/testfile_name_error.rb");

                Result r = call(() -> ObjectPackage.kernelRequire(context, name));
                assertNotNull(r.err(), "Expected error not to be nil");

                Throwable expectedErr = ObjectPackage.newException("something went wrong");
                if (!deepEqual(expectedErr, kernel_cause(r.err()))) {
                    fail("Expected error to equal\n" + expectedErr + "\n\tgot\n" + r.err());
                }

                kernel_checkLoadedFeatures(env, ObjectPackage.newArray());
            }),
            dynamicTest("already loaded", () -> {
                kernel_fixtures();
                String abs = kernel_abs("./fixtures/testfile.rb");
                Environment env = ObjectPackage.newEnvironment();
                env.setGlobal("$LOADED_FEATURES", ObjectPackage.newArray(str(abs)));
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, e) -> ObjectPackage.TRUE;

                callContext_ context = kernel_requireContext(env, eval);
                String_ name = str("./fixtures/testfile.rb");

                Result r = call(() -> ObjectPackage.kernelRequire(context, name));
                assertNull(r.err(), () -> "Expected no error, got " + r.err());

                assertInstanceOf(Boolean_.class, r.result(), "Expected Boolean");
                Boolean_ boolean_ = (Boolean_) r.result();

                assertSame(ObjectPackage.FALSE, boolean_, "Expected return to equal FALSE, got TRUE");

                kernel_checkLoadedFeatures(env, ObjectPackage.newArray(str(abs)));
            }));
    }

    // go: object.TestKernelExtend
    @org.junit.jupiter.api.Order(57)
    @Test
    void TestKernelExtend() {
        Object_ objectToExtend = new Object_();
        Environment env = ObjectPackage.newEnvironment();
        env.set("foo", objectToExtend);
        callContext_ context = callContext(env, null, objectToExtend);

        Map<String, RubyMethod> methods = new HashMap<>();
        methods.put("foo", ObjectPackage.publicMethod(null));
        Module_ module = ObjectPackage.newModule_("Ext", methods, null);

        Result r = call(() -> ObjectPackage.kernelExtend(context, module));

        checkError(r.err(), null);

        assertInstanceOf(extendedObject.class, r.result(), "Expected result to be an extendedObject");
        extendedObject extended = (extendedObject) r.result();

        if (!deepEqual(objectToExtend, extended.rubyObject)) {
            fail("Expected result to equal " + objectToExtend + ", got " + extended.rubyObject);
        }

        methodSet_ expectedMethods = new methodSet_();
        expectedMethods.methods = new HashMap<>();
        mixin expectedMixin = new mixin();
        expectedMixin.rubyClassObject = (RubyClassObject) objectToExtend.class_();
        expectedMixin.modules = new ArrayList<>(List.of(module));
        eigenclass expectedClass = new eigenclass();
        expectedClass.methods = expectedMethods;
        expectedClass.wrappedClass = expectedMixin;
        expectedClass.environment = ObjectPackage.newEnvironment();

        if (!deepEqual(expectedClass, extended.class_())) {
            fail("Expected wrapped class to equal\n" + expectedClass + "\n\tgot\n" + extended.class_());
        }

        Optional<RubyObject> actual = env.get("foo");
        assertTrue(actual.isPresent(), "Not found in env");

        if (!deepEqual(extended, actual.get())) {
            fail("Expected context receiver to equal\n" + extended + "\n\tgot\n" + actual.get());
        }
    }

    // go: object.TestKernelBlockGiven
    @org.junit.jupiter.api.Order(58)
    @TestFactory
    Stream<DynamicTest> TestKernelBlockGiven() {
        return Stream.of(
            dynamicTest("block present", () -> {
                Object_ object = new Object_();
                Environment env = ObjectPackage.newEnvironment();
                Proc block = new Proc();
                Self self = new Self();
                self.rubyObject = object;
                self.block = block;
                self.name = "foo";
                callContext_ context = callContext(env, null, self);

                Result r = call(() -> ObjectPackage.kernelBlockGiven(context));

                checkError(r.err(), null);

                checkResult(r.result(), ObjectPackage.TRUE);
            }),
            dynamicTest("no block present", () -> {
                Object_ object = new Object_();
                Environment env = ObjectPackage.newEnvironment();
                Self self = new Self();
                self.rubyObject = object;
                self.name = "foo";
                callContext_ context = callContext(env, null, self);

                Result r = call(() -> ObjectPackage.kernelBlockGiven(context));

                checkError(r.err(), null);

                checkResult(r.result(), ObjectPackage.FALSE);
            }));
    }

    private static Proc kernel_tapBlock(boolean withParam) {
        Proc block = new Proc();
        block.parameters = new ArrayList<>();
        if (withParam) {
            ast.FunctionParameter p = new ast.FunctionParameter();
            ast.Identifier id = new ast.Identifier();
            id.value = "o";
            p.name = id;
            block.parameters.add(p);
        }
        ast.BlockStatement body = new ast.BlockStatement();
        body.statements = new ArrayList<>();
        block.body = body;
        block.env = ObjectPackage.newEnvironment();
        return block;
    }

    // go: object.TestKernelTap
    @org.junit.jupiter.api.Order(59)
    @TestFactory
    Stream<DynamicTest> TestKernelTap() {
        return Stream.of(
            dynamicTest("with block", () -> {
                Object_ object = new Object_();
                Environment env = ObjectPackage.newEnvironment();
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, e) -> ObjectPackage.TRUE;
                callContext_ context = callContext(env, eval, object);

                Proc block = kernel_tapBlock(true);

                Result r = call(() -> ObjectPackage.kernelTap(context, block));

                checkError(r.err(), null);

                checkResult(r.result(), object);
            }),
            dynamicTest("with args and block", () -> {
                Object_ object = new Object_();
                Environment env = ObjectPackage.newEnvironment();
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, e) -> ObjectPackage.TRUE;
                callContext_ context = callContext(env, eval, object);

                Proc block = kernel_tapBlock(true);

                Result r = call(() -> ObjectPackage.kernelTap(context, ObjectPackage.NIL, block));

                Throwable expected = ObjectPackage.newWrongNumberOfArgumentsError(0, 1);

                checkError(r.err(), expected);
            }),
            dynamicTest("without block", () -> {
                Object_ object = new Object_();
                Environment env = ObjectPackage.newEnvironment();
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, e) -> ObjectPackage.TRUE;
                callContext_ context = callContext(env, eval, object);

                Result r = call(() -> ObjectPackage.kernelTap(context));

                Throwable expectedError = ObjectPackage.newNoBlockGivenLocalJumpError();

                checkError(r.err(), expectedError);
            }),
            dynamicTest("with block error", () -> {
                Object_ object = new Object_();
                Environment env = ObjectPackage.newEnvironment();
                BiFunction<ast.Node, Environment, RubyObject> eval = (node, e) -> {
                    throw ObjectPackage.newException("An error");
                };
                callContext_ context = callContext(env, eval, object);

                Proc block = kernel_tapBlock(false);

                Result r = call(() -> ObjectPackage.kernelTap(context, block));

                Throwable expected = ObjectPackage.newException("An error");

                checkError(r.err(), expected);
            }));
    }

    // go: object.TestKernelToS
    @org.junit.jupiter.api.Order(60)
    @TestFactory
    Stream<DynamicTest> TestKernelToS() {
        return Stream.of(
            dynamicTest("object as receiver", () -> {
                callContext_ context = callContext(null, null, new Module_());

                Result r = call(() -> ObjectPackage.kernelToS(context));

                checkError(r.err(), null);

                String_ expected = str("#<Module:" + kernel_pointer(context.receiver) + ">");

                checkResult(r.result(), expected);
            }),
            dynamicTest("self object as receiver", () -> {
                Self self = new Self();
                self.rubyObject = new Module_();
                self.name = "foo";
                callContext_ context = callContext(null, null, self);

                Result r = call(() -> ObjectPackage.kernelToS(context));

                checkError(r.err(), null);

                String_ expected = str("#<Module:" + kernel_pointer(self.rubyObject) + ">");

                checkResult(r.result(), expected);
            }));
    }

    // go: object.TestKernelRaise
    @org.junit.jupiter.api.Order(61)
    @TestFactory
    Stream<DynamicNode> TestKernelRaise() {
        // Go builds the shared context once up front; here lazily on first use inside a test (stubs may fail).
        callContext_[] shared = {null};
        Supplier<callContext_> context = () -> {
            if (shared[0] == null) {
                Self object = new Self();
                object.rubyObject = new Object_();
                object.name = "x";
                Environment env = ObjectPackage.newMainEnvironment();
                shared[0] = callContext(env, null, object);
            }
            return shared[0];
        };

        return Stream.<DynamicNode>of(
            dynamicTest("without args", () -> {
                Result r = call(() -> ObjectPackage.kernelRaise(context.get()));

                checkResult(r.result(), null);

                checkError(r.err(), ObjectPackage.newRuntimeError(""));
            }),
            dynamicContainer("with 1 arg", Stream.<DynamicNode>of(
                dynamicTest("string argument", () -> {
                    Result r = call(() -> ObjectPackage.kernelRaise(context.get(), str("ouch")));

                    checkResult(r.result(), null);

                    checkError(r.err(), ObjectPackage.newRuntimeError("ouch"));
                }),
                dynamicContainer("class argument", Stream.<DynamicNode>of(
                    dynamicTest("exception class", () -> {
                        Result r = call(() -> ObjectPackage.kernelRaise(context.get(), ObjectPackage.standardErrorClass));

                        checkResult(r.result(), null);

                        checkError(r.err(), kernel_standardError("StandardError"));
                    }),
                    dynamicTest("other class", () -> {
                        Result r = call(() -> ObjectPackage.kernelRaise(context.get(), ObjectPackage.stringClass));

                        checkResult(r.result(), null);

                        TypeError expected = new TypeError();
                        expected.message = "exception class/object expected";
                        checkError(r.err(), expected);
                    }),
                    dynamicTest("object with #exception returning exception", () -> {
                        MethodFunc exceptionFn = (c, args) -> kernel_standardError("err");
                        Map<String, RubyMethod> methods = new HashMap<>();
                        methods.put("exception", ObjectPackage.publicMethod(exceptionFn));
                        extendedObject obj = new extendedObject();
                        obj.rubyObject = new Object_();
                        obj.class_ = ObjectPackage.newEigenclass(ObjectPackage.objectClass, methods);
                        obj.environment = ObjectPackage.newEnvironment();

                        Result r = call(() -> ObjectPackage.kernelRaise(context.get(), obj));

                        checkResult(r.result(), null);

                        checkError(r.err(), kernel_standardError("err"));
                    }))))));
    }
    private static Self function_self(RubyObject obj, String name) {
        Self s = new Self();
        s.rubyObject = obj;
        s.name = name;
        return s;
    }

    private static FunctionParameter function_param(String name, RubyObject default_) {
        FunctionParameter p = new FunctionParameter();
        p.name = name;
        p.default_ = default_;
        return p;
    }

    /** Go: check {@code evalEnv.Get(name)} is present (FailNow otherwise) and deeply equals expected. */
    private static void function_assertEnvHas(Environment evalEnv, String name, RubyObject expected) {
        Optional<RubyObject> actual = evalEnv.get(name);
        assertTrue(actual.isPresent(), "Expected function parameter " + name + " to be in Eval env");
        assertDeepEqual(expected, actual.get());
    }

    // go: object.TestFunctionCall
    @org.junit.jupiter.api.Order(73)
    @TestFactory
    Stream<DynamicNode> TestFunctionCall() {
        return Stream.<DynamicNode>of(
            dynamicTest("calls CallContext#Eval with its Body", () -> {
                ast.BlockStatement functionBody = new ast.BlockStatement();
                ast.ExpressionStatement stmt = new ast.ExpressionStatement();
                ast.IntegerLiteral lit = new ast.IntegerLiteral();
                lit.value = 13;
                stmt.expression = lit;
                functionBody.statements = new ArrayList<>(List.of(stmt));

                Function function = new Function();
                function.body = functionBody;

                Object[] actualEvalNode = new Object[1];
                callContext_ context = callContext(
                    ObjectPackage.newMainEnvironment(),
                    (node, env) -> {
                        actualEvalNode[0] = node;
                        return null;
                    },
                    null);

                mustCall(function.call(context));

                ast.Node expected = functionBody;
                assertDeepEqual(expected, actualEvalNode[0]);
            }),
            dynamicTest("returns any error returned by CallContext#Eval", () -> {
                RuntimeException evalErr = new RuntimeException("An error");

                callContext_ context = callContext(
                    ObjectPackage.newMainEnvironment(),
                    (node, env) -> {
                        throw evalErr;
                    },
                    null);

                Function function = new Function();
                function.parameters = new ArrayList<>();

                Result r = call(() -> function.call(context));

                assertDeepEqual(evalErr, r.err());
            }),
            dynamicTest("uses the function env as env for CallContext#Eval", () -> {
                Environment contextEnv = ObjectPackage.newEnvironment();
                contextEnv.set("self", function_self(integer(42), "context self"));
                contextEnv.set("bar", str("not reachable in Eval"));
                Environment[] evalEnv = new Environment[1];
                callContext_ context = callContext(
                    contextEnv,
                    (node, env) -> {
                        evalEnv[0] = env;
                        return null;
                    },
                    null);

                Environment functionEnv = ObjectPackage.newEnvironment();
                functionEnv.set("foo", sym("bar"));
                Function function = new Function();
                function.parameters = new ArrayList<>();
                function.env = functionEnv;

                mustCall(function.call(context));

                {
                    RubyObject expected = sym("bar");
                    Optional<RubyObject> actual = evalEnv[0].get("foo");

                    assertTrue(actual.isPresent(), "Expected key 'foo' to be in Eval env");

                    assertDeepEqual(expected, actual.get());
                }

                assertTrue(evalEnv[0].get("bar").isEmpty(), "Expected key 'bar' not to be in Eval env");

                {
                    RubyObject expected = function_self(integer(42), "context self");
                    RubyObject actual = evalEnv[0].get("self").orElse(null);
                    assertDeepEqual(expected, actual);
                    assertNotSame(expected, actual, "Expected Eval env self to be a new Self object");
                }
            }),
            dynamicContainer("puts the Call args into the env for CallContext#Eval", function_argsIntoEnv()),
            dynamicContainer("returns the object returned by CallContext#Eval", Stream.of(
                dynamicTest("vanilla object", () -> {
                    callContext_ context = callContext(
                        ObjectPackage.newMainEnvironment(), (node, env) -> integer(8), null);

                    Function function = new Function();

                    Result r = call(() -> function.call(context));

                    RubyObject expected = integer(8);

                    assertDeepEqual(expected, r.result());
                }),
                dynamicTest("wrapped into a return value", () -> {
                    callContext_ context = callContext(
                        ObjectPackage.newMainEnvironment(),
                        (node, env) -> {
                            ReturnValue rv = new ReturnValue();
                            rv.value = integer(8);
                            return rv;
                        },
                        null);

                    Function function = new Function();

                    Result r = call(() -> function.call(context));

                    RubyObject expected = integer(8);

                    assertDeepEqual(expected, r.result());
                }))),
            dynamicTest("extracts the Call block from the rest of the arguments", () -> {
                Environment contextEnv = ObjectPackage.newEnvironment();
                contextEnv.set("self", function_self(integer(42), "context self"));

                Environment[] evalEnv = new Environment[1];
                callContext_ context = callContext(
                    contextEnv,
                    (node, env) -> {
                        evalEnv[0] = env;
                        return null;
                    },
                    null);

                Function function = new Function();
                function.parameters = new ArrayList<>(List.of(function_param("x", null)));

                mustCall(function.call(context, str("the x value"), new Proc()));

                int actual = evalEnv[0].getAll().size();
                int expected = 2; // `self` and `x`

                assertEquals(expected, actual, "Expected Eval env to have " + expected + " items, got " + actual);
            }),
            dynamicTest("propagates the Call block to CallContext#Eval", () -> {
                Environment contextEnv = ObjectPackage.newEnvironment();
                contextEnv.set("self", function_self(integer(42), "context self"));

                Environment[] evalEnv = new Environment[1];
                callContext_ context = callContext(
                    contextEnv,
                    (node, env) -> {
                        evalEnv[0] = env;
                        return null;
                    },
                    null);

                Function function = new Function();
                function.parameters = new ArrayList<>();

                Proc given = new Proc();
                given.argumentCountMandatory = true;
                mustCall(function.call(context, given));

                Proc expected = new Proc();
                expected.argumentCountMandatory = true;
                RubyObject envSelf = evalEnv[0].get("self").orElse(null);
                Self self = assertInstanceOf(Self.class, envSelf);
                Proc actual = self.block;
                assertDeepEqual(expected, actual);
            }),
            function_validates());
    }

    private Stream<DynamicNode> function_argsIntoEnv() {
        Environment contextEnv = ObjectPackage.newEnvironment();
        contextEnv.set("self", function_self(integer(42), "context self"));
        Environment[] evalEnv = new Environment[1];
        callContext_ context = callContext(
            contextEnv,
            (node, env) -> {
                evalEnv[0] = env;
                return null;
            },
            null);

        return Stream.of(
            dynamicTest("without default params", () -> {
                Function function = new Function();
                function.parameters = new ArrayList<>(List.of(function_param("foo", null), function_param("bar", null)));

                mustCall(function.call(context, integer(300), sym("sym")));

                function_assertEnvHas(evalEnv[0], "foo", integer(300));
                function_assertEnvHas(evalEnv[0], "bar", sym("sym"));
            }),
            dynamicTest("with default params", () -> {
                assumeTrue(false, "t.Skip()");
                Function function = new Function();
                function.parameters = new ArrayList<>(List.of(
                    function_param("foo", integer(12)), function_param("bar", null), function_param("qux", null)));

                mustCall(function.call(context, integer(300), sym("sym")));

                function_assertEnvHas(evalEnv[0], "foo", integer(12));
                function_assertEnvHas(evalEnv[0], "bar", integer(300));
                function_assertEnvHas(evalEnv[0], "qux", sym("sym"));
            }));
    }

    private DynamicContainer function_validates() {
        callContext_ context = callContext(ObjectPackage.newMainEnvironment(), (node, env) -> null, null);

        Function function = new Function();
        function.parameters = new ArrayList<>();

        return dynamicContainer("validates that the arguments match the function parameters", Stream.of(
            dynamicTest("without block argument", () -> {
                ArgumentError expected = ObjectPackage.newWrongNumberOfArgumentsError(0, 1);

                Result r = call(() -> function.call(context, str("foo")));

                assertDeepEqual(expected, r.err());
            }),
            dynamicTest("with block argument", () -> {
                Result r = call(() -> function.call(context, new Proc()));

                assertNull(r.err(), () -> "Expected no error, got " + r.err());
            }),
            dynamicTest("with default arguments", () -> {
                function.parameters = new ArrayList<>(List.of(
                    function_param("x", ObjectPackage.TRUE), function_param("y", null)));

                Result r = call(() -> function.call(context, integer(8)));

                assertNull(r.err(), () -> "Expected no error, got " + r.err());
            })));
    }

    // ---- module_test.go / send_test.go helpers (no Go counterpart) ----

    /** Go {@code &class{name: …, instanceMethods: …, superClass: …}} literal. */
    private static class_ module_cls(String name, SettableMethodSet instanceMethods, RubyClass superClass) {
        class_ c = new class_();
        c.name = name;
        c.instanceMethods = instanceMethods;
        c.superClass = superClass;
        return c;
    }

    /** Go {@code &Self{RubyObject: obj, Name: name}} literal. */
    private static Self module_self(RubyObject obj, String name) {
        Self s = new Self();
        s.rubyObject = obj;
        s.name = name;
        return s;
    }

    /** Go {@code %p} of a pointer: Java has no addresses, the identity hash plays the pointer. */
    private static String module_pointer(Object o) {
        return "0x" + Long.toHexString(System.identityHashCode(o));
    }

    private static Map<String, RubyMethod> module_superClassMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("super_foo", ObjectPackage.publicMethod(null));
        m.put("super_bar", ObjectPackage.publicMethod(null));
        m.put("private_super_foo", ObjectPackage.privateMethod(null));
        return m;
    }

    private static Map<String, RubyMethod> module_contextMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("foo", ObjectPackage.publicMethod(null));
        m.put("bar", ObjectPackage.publicMethod(null));
        m.put("private_foo", ObjectPackage.privateMethod(null));
        return m;
    }

    /** Shared body of the four "instance methods" cases: all elements are symbols, compare sorted inspect strings. */
    private static void module_checkSymbolMethods(RubyObject result, List<String> expectedMethods) {
        Array array = assertInstanceOf(Array.class, result);
        List<String> methods = new ArrayList<>();
        for (RubyObject elem : array.elements) {
            Symbol s = assertInstanceOf(Symbol.class, elem, "Expected all elements to be symbols");
            methods.add(s.inspect());
        }
        assertEquals(expectedMethods.size(), array.elements.size());
        List<String> expectedSorted = new ArrayList<>(expectedMethods);
        java.util.Collections.sort(expectedSorted);
        java.util.Collections.sort(methods);
        assertEquals(expectedSorted, methods);
    }

    /** Shared body of the ancestors cases. */
    private static void module_checkAncestors(RubyObject result, List<String> expectedAncestors) {
        Array array = assertInstanceOf(Array.class, result);
        assertEquals(expectedAncestors.size(), array.elements.size());
        assertEquals("[" + String.join(", ", expectedAncestors) + "]", array.inspect());
    }

    private static Map<String, RubyMethod> send_superMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("a_super_method", ObjectPackage.publicMethod((context, args) -> ObjectPackage.TRUE));
        m.put("a_private_super_method", ObjectPackage.privateMethod((context, args) -> ObjectPackage.FALSE));
        return m;
    }

    private static Map<String, RubyMethod> send_methods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("a_method", ObjectPackage.publicMethod((context, args) -> ObjectPackage.TRUE));
        m.put("another_method", ObjectPackage.publicMethod((context, args) -> ObjectPackage.FALSE));
        m.put("a_private_method", ObjectPackage.privateMethod((context, args) -> ObjectPackage.FALSE));
        return m;
    }

    /** {@code errors.Cause(err)}: innermost cause; nil stays nil. */
    private static Throwable send_cause(Throwable err) {
        if (err == null) {
            return null;
        }
        while (err.getCause() != null) {
            err = err.getCause();
        }
        return err;
    }

    private static testRubyObject send_testObject(String name) {
        testRubyObject o = new testRubyObject();
        o.class_ = module_cls(
            "base class",
            ObjectPackage.newMethodSet(new HashMap<>()),
            ObjectPackage.objectClass);
        o.name = name;
        return o;
    }

    /** The {@code fn} of every TestAddMethod case. */
    private static Function send_fn() {
        Function fn = new Function();
        FunctionParameter p = new FunctionParameter();
        p.name = "x";
        fn.parameters = new ArrayList<>(List.of(p));
        environment_ env = new environment_();
        env.store = new HashMap<>();
        fn.env = env;
        fn.body = null;
        return fn;
    }

    private static eigenclass send_barEigenclass() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("bar", ObjectPackage.publicMethod((context, args) -> ObjectPackage.NIL));
        return ObjectPackage.newEigenclass(ObjectPackage.objectClass, m);
    }

    private static class_ send_baseWithSuper(Map<String, RubyMethod> methods) {
        return module_cls(
            "base class",
            ObjectPackage.newMethodSet(methods),
            module_cls("super class", ObjectPackage.newMethodSet(send_superMethods()), ObjectPackage.basicObjectClass));
    }

    // ---- module_test.go ----

    // go: object.TestModule_hashKey
    @org.junit.jupiter.api.Order(63)
    @Test
    void TestModule_hashKey() {
        Module_ hello1 = new Module_();
        hello1.name = "Hello World";
        Module_ hello2 = new Module_();
        hello2.name = "Hello World";
        Module_ diff1 = new Module_();
        diff1.name = "My name is johnny";
        Module_ diff2 = new Module_();
        diff2.name = "My name is johnny";

        assertEquals(hello1.hashKey(), hello2.hashKey(), "strings with same content have different hash keys");
        assertEquals(diff1.hashKey(), diff2.hashKey(), "strings with same content have different hash keys");
        assertNotEquals(hello1.hashKey(), diff1.hashKey(), "strings with different content have same hash keys");
    }

    // go: object.TestModuleToS
    @org.junit.jupiter.api.Order(64)
    @TestFactory
    Stream<DynamicTest> TestModuleToS() {
        return Stream.of(
            dynamicTest("class as receiver", () -> {
                callContext_ context = callContext(null, null, ObjectPackage.moduleClass);

                Result r = call(() -> ObjectPackage.moduleToS(context));

                checkError(r.err(), null);
                checkResult(r.result(), str("Module"));
            }),
            dynamicTest("object as receiver", () -> {
                callContext_ context = callContext(null, null, new Module_());

                Result r = call(() -> ObjectPackage.moduleToS(context));

                checkError(r.err(), null);
                checkResult(r.result(), str("#<Module:" + module_pointer(context.receiver) + ">"));
            }),
            dynamicTest("self object as receiver", () -> {
                Self self = module_self(new Module_(), "foo");
                callContext_ context = callContext(null, null, self);

                Result r = call(() -> ObjectPackage.moduleToS(context));

                checkError(r.err(), null);
                checkResult(r.result(), str("#<Module:" + module_pointer(self.rubyObject) + ">"));
            }),
            dynamicTest("self class as receiver", () -> {
                Self self = module_self(ObjectPackage.moduleClass, "foo");
                callContext_ context = callContext(null, null, self);

                Result r = call(() -> ObjectPackage.moduleToS(context));

                checkError(r.err(), null);
                checkResult(r.result(), str("Module"));
            }));
    }

    // go: object.TestModuleAncestors
    @org.junit.jupiter.api.Order(65)
    @TestFactory
    Stream<DynamicNode> TestModuleAncestors() {
        record Case(Supplier<RubyClassObject> clazz, List<String> expectedAncestors) {}
        return Stream.<DynamicNode>of(
            dynamicTest("class extending from BasicObject", () -> {
                callContext_ context = callContext(
                    null, null, module_cls("BasicObjectAsParent", null, ObjectPackage.basicObjectClass));

                Result r = call(() -> ObjectPackage.moduleAncestors(context));

                checkError(r.err(), null);
                Array array = assertInstanceOf(Array.class, r.result());
                assertEquals(2, array.elements.size(), "Expected one ancestor");
                assertEquals("[BasicObjectAsParent, BasicObject]", array.inspect());
            }),
            dynamicTest("class with mixed in modules", () -> {
                callContext_ context = callContext(
                    null,
                    null,
                    ObjectPackage.newMixin(
                        module_cls("BasicObjectAsParent", null, ObjectPackage.basicObjectClass),
                        ObjectPackage.kernelModule));

                Result r = call(() -> ObjectPackage.moduleAncestors(context));

                checkError(r.err(), null);
                Array array = assertInstanceOf(Array.class, r.result());
                assertEquals(3, array.elements.size());
                assertEquals("[BasicObjectAsParent, Kernel, BasicObject]", array.inspect());
            }),
            dynamicContainer(
                "core class hierarchies",
                Stream.of(
                        new Case(() -> ObjectPackage.basicObjectClass, List.of("BasicObject")),
                        new Case(() -> ObjectPackage.objectClass, List.of("Object", "Kernel", "BasicObject")))
                    .map(testCase -> dynamicTest(testCase.clazz().get().inspect(), () -> {
                        callContext_ context = callContext(null, null, testCase.clazz().get());

                        Result r = call(() -> ObjectPackage.moduleAncestors(context));

                        checkError(r.err(), null);
                        module_checkAncestors(r.result(), testCase.expectedAncestors());
                    }))));
    }

    // go: object.TestModuleIncludedModules
    @org.junit.jupiter.api.Order(66)
    @Test
    void TestModuleIncludedModules() {
        callContext_ context = callContext(
            null,
            null,
            module_cls(
                "", null, ObjectPackage.newMixin(ObjectPackage.basicObjectClass, ObjectPackage.kernelModule)));

        Result r = call(() -> ObjectPackage.moduleIncludedModules(context));

        checkError(r.err(), null);
        Array array = assertInstanceOf(Array.class, r.result());
        List<String> expectedModules = List.of("Kernel");
        assertEquals(expectedModules.size(), array.elements.size());
        assertEquals("[" + String.join(", ", expectedModules) + "]", array.inspect());
    }

    // go: object.TestModuleInstanceMethods
    @org.junit.jupiter.api.Order(67)
    @TestFactory
    Stream<DynamicTest> TestModuleInstanceMethods() {
        return Stream.of(
            dynamicTest("without superclass", () -> {
                callContext_ context = callContext(
                    null,
                    null,
                    module_cls("", ObjectPackage.newMethodSet(module_contextMethods()), null));

                Result r = call(() -> ObjectPackage.modulePublicInstanceMethods(context));

                checkError(r.err(), null);
                module_checkSymbolMethods(r.result(), List.of(":foo", ":bar"));
            }),
            dynamicTest("with superclass", () -> {
                callContext_ context = callContext(
                    null,
                    null,
                    module_cls(
                        "",
                        ObjectPackage.newMethodSet(module_contextMethods()),
                        module_cls("", ObjectPackage.newMethodSet(module_superClassMethods()), null)));

                Result r = call(() -> ObjectPackage.modulePublicInstanceMethods(context));

                checkError(r.err(), null);
                module_checkSymbolMethods(r.result(), List.of(":foo", ":bar", ":super_foo", ":super_bar"));
            }),
            dynamicTest("with superclass but boolean arg false", () -> {
                callContext_ context = callContext(
                    null,
                    null,
                    module_cls(
                        "",
                        ObjectPackage.newMethodSet(module_contextMethods()),
                        module_cls("", ObjectPackage.newMethodSet(module_superClassMethods()), null)));

                Result r = call(() -> ObjectPackage.modulePublicInstanceMethods(context, ObjectPackage.FALSE));

                checkError(r.err(), null);
                module_checkSymbolMethods(r.result(), List.of(":foo", ":bar"));
            }),
            dynamicTest("with superclass and boolean arg true", () -> {
                callContext_ context = callContext(
                    null,
                    null,
                    module_cls(
                        "",
                        ObjectPackage.newMethodSet(module_contextMethods()),
                        module_cls("", ObjectPackage.newMethodSet(module_superClassMethods()), null)));

                Result r = call(() -> ObjectPackage.modulePublicInstanceMethods(context, ObjectPackage.TRUE));

                checkError(r.err(), null);
                module_checkSymbolMethods(r.result(), List.of(":foo", ":bar", ":super_foo", ":super_bar"));
            }));
    }

    private static callContext_ module_appendFeaturesArgContext() {
        class_ c = module_cls("", null, ObjectPackage.objectClass);
        c.environment = ObjectPackage.newEnvironment();
        return callContext(null, null, module_self(c, "X"));
    }

    // go: object.TestModuleAppendFeatures
    @org.junit.jupiter.api.Order(68)
    @TestFactory
    Stream<DynamicTest> TestModuleAppendFeatures() {
        return Stream.of(
            dynamicTest("argument validation", () -> {
                callContext_ context = module_appendFeaturesArgContext();

                Result r = call(() -> ObjectPackage.moduleAppendFeatures(context, integer(2)));

                checkError(r.err(), ObjectPackage.newWrongArgumentTypeError(new Module_(), new Integer_()));
            }),
            dynamicTest("return value", () -> {
                callContext_ context = module_appendFeaturesArgContext();
                Module_ module = ObjectPackage.newModule("foo", null);

                Result r = call(() -> ObjectPackage.moduleAppendFeatures(context, module));

                checkError(r.err(), null);
                checkResult(r.result(), module);
            }),
            dynamicTest("add constants", () -> {
                Environment outer = ObjectPackage.newEnvironment();
                outer.set("A", str("foo"));
                outer.set("C", sym("bar"));
                Environment env = ObjectPackage.newEnclosedEnvironment(outer);
                env.set("A", integer(4));
                env.set("B", integer(6));
                Module_ receiver = ObjectPackage.newModule("X", env);
                callContext_ context = callContext(null, null, module_self(receiver, "X"));

                Module_ module = ObjectPackage.newModule("foo", null);

                call(() -> ObjectPackage.moduleAppendFeatures(context, module));

                Optional<RubyObject> a = module.get("A");
                assertTrue(a.isPresent(), "Expected constant A to be within module env");
                checkResult(integer(4), a.get());

                Optional<RubyObject> b = module.get("B");
                assertTrue(b.isPresent(), "Expected constant B to be within module env");
                checkResult(integer(6), b.get());

                Optional<RubyObject> c = module.get("C");
                assertTrue(c.isPresent(), "Expected constant C to be within module env");
                checkResult(sym("bar"), c.get());
            }),
            dynamicTest("add instance variables", () -> {
                Environment outer = ObjectPackage.newEnvironment();
                outer.set("@foo", str("foo"));
                outer.set("@qux", sym("bar"));
                Environment env = ObjectPackage.newEnclosedEnvironment(outer);
                env.set("@foo", integer(4));
                env.set("@bar", integer(6));
                Module_ receiver = ObjectPackage.newModule("X", env);
                callContext_ context = callContext(null, null, module_self(receiver, "X"));

                Module_ module = ObjectPackage.newModule("foo", null);

                call(() -> ObjectPackage.moduleAppendFeatures(context, module));

                Optional<RubyObject> a = module.get("@foo");
                assertTrue(a.isPresent(), "Expected module variable foo to be within module env");
                checkResult(integer(4), a.get());

                Optional<RubyObject> b = module.get("@bar");
                assertTrue(b.isPresent(), "Expected module variable bar to be within module env");
                checkResult(integer(6), b.get());

                Optional<RubyObject> c = module.get("@qux");
                assertTrue(c.isPresent(), "Expected module variable qux to be within module env");
                checkResult(sym("bar"), c.get());
            }),
            dynamicTest("does not add local variables", () -> {
                Environment outer = ObjectPackage.newEnvironment();
                outer.set("foo", str("foo"));
                outer.set("qux", sym("bar"));
                Environment env = ObjectPackage.newEnclosedEnvironment(outer);
                env.set("foo", integer(4));
                env.set("bar", integer(6));
                Module_ receiver = ObjectPackage.newModule("X", env);
                callContext_ context = callContext(null, null, module_self(receiver, "X"));

                Module_ module = ObjectPackage.newModule("foo", null);

                call(() -> ObjectPackage.moduleAppendFeatures(context, module));

                assertTrue(module.get("foo").isEmpty(), "Expected local variable foo not to be within module env");
                assertTrue(module.get("bar").isEmpty(), "Expected local variable bar not to be within module env");
                assertTrue(module.get("qux").isEmpty(), "Expected local variable qux not to be within module env");
            }),
            dynamicTest("add methods", () -> {
                Map<String, RubyMethod> methods = new HashMap<>();
                methods.put("a", null);
                methods.put("b", null);
                methods.put("c", null);
                Module_ receiver = ObjectPackage.newModule_("X", methods, null);
                callContext_ context = callContext(null, null, module_self(receiver, "X"));

                Module_ module = ObjectPackage.newModule("foo", null);

                call(() -> ObjectPackage.moduleAppendFeatures(context, module));

                MethodSet moduleMethods = module.class_.methods();

                assertTrue(moduleMethods.get("a").isPresent(), "Expected method a to be within module class");
                assertTrue(moduleMethods.get("b").isPresent(), "Expected method b to be within module class");
                assertTrue(moduleMethods.get("c").isPresent(), "Expected method c to be within module class");
            }));
    }

    // go: object.TestModuleInclude
    @org.junit.jupiter.api.Order(69)
    @TestFactory
    Stream<DynamicTest> TestModuleInclude() {
        return Stream.of(
            dynamicTest("argument validation", () -> {
                callContext_ context = callContext(null, null, module_self(ObjectPackage.newModule("X", null), "X"));

                Result r = call(() -> ObjectPackage.moduleInclude(context));

                checkError(r.err(), ObjectPackage.newWrongNumberOfArgumentsError(1, 0));

                r = call(() -> ObjectPackage.moduleInclude(context, integer(2), ObjectPackage.newModule("X", null)));

                checkError(r.err(), ObjectPackage.newWrongArgumentTypeError(new Module_(), new Integer_()));

                r = call(() -> ObjectPackage.moduleInclude(context, ObjectPackage.newModule("X", null), sym("d")));

                checkError(r.err(), ObjectPackage.newWrongArgumentTypeError(new Module_(), new Symbol()));
            }),
            dynamicTest("return value", () -> {
                callContext_ context = callContext(null, null, module_self(ObjectPackage.newModule("X", null), "X"));
                Module_ module = ObjectPackage.newModule("foo", null);

                Result r = call(() -> ObjectPackage.moduleInclude(context, module));

                checkError(r.err(), null);
                checkResult(r.result(), context.receiver);
            }),
            dynamicTest("calls #append_features on each parameter in reverse order", () -> {
                objects calls = new objects();
                RubyMethod mockMethod = ObjectPackage.withArity(
                    1,
                    ObjectPackage.privateMethod((ctx, args) -> {
                        if (!(args[0] instanceof Module_ mod)) {
                            throw ObjectPackage.newWrongArgumentTypeError(null, args[0]);
                        }
                        calls.add(mod);
                        return mod;
                    }));
                Map<String, RubyMethod> methods = new HashMap<>();
                methods.put("append_features", mockMethod);
                callContext_ context = callContext(
                    null, null, module_self(ObjectPackage.newModule_("X", methods, null), "X"));
                Module_ module1 = ObjectPackage.newModule("foo", null);
                Module_ module2 = ObjectPackage.newModule("bar", null);
                Module_ module3 = ObjectPackage.newModule("qux", null);

                Result r = call(() -> ObjectPackage.moduleInclude(context, module1, module2, module3));

                checkError(r.err(), null);

                assertEquals(3, calls.size(), "Expected #append_features to be called 3 times");

                objects expected = new objects();
                expected.add(module3);
                expected.add(module2);
                expected.add(module1);
                assertDeepEqual(expected, calls);
            }));
    }

    // ---- send_test.go ----

    // go: object.TestSend
    @org.junit.jupiter.api.Order(74)
    @TestFactory
    Stream<DynamicTest> TestSend() {
        record Case(String method, RubyObject expectedResult, Throwable expectedError) {}
        return Stream.of(
            dynamicTest("normal object as context", () -> {
                testRubyObject receiver = new testRubyObject();
                receiver.class_ = send_baseWithSuper(send_methods());
                callContext_ context = callContext(null, null, receiver);

                List<Case> tests = List.of(
                    new Case("a_method", ObjectPackage.TRUE, null),
                    new Case("another_method", ObjectPackage.FALSE, null),
                    new Case("a_super_method", ObjectPackage.TRUE, null),
                    new Case(
                        "a_private_method",
                        null,
                        ObjectPackage.newPrivateNoMethodError(context.receiver, "a_private_method")),
                    new Case(
                        "a_private_super_method",
                        null,
                        ObjectPackage.newPrivateNoMethodError(context.receiver, "a_private_super_method")),
                    new Case(
                        "unknown_method",
                        null,
                        ObjectPackage.newNoMethodError(context.receiver, "unknown_method")));

                for (Case testCase : tests) {
                    Result r = call(() -> ObjectPackage.send(context, testCase.method()));

                    checkError(send_cause(r.err()), testCase.expectedError());

                    checkResult(r.result(), testCase.expectedResult());
                }
            }),
            dynamicTest("self as context", () -> {
                testRubyObject inner = new testRubyObject();
                inner.class_ = send_baseWithSuper(send_methods());
                callContext_ context = callContext(null, null, module_self(inner, "main"));

                List<Case> tests = List.of(
                    new Case("a_method", ObjectPackage.TRUE, null),
                    new Case("another_method", ObjectPackage.FALSE, null),
                    new Case("a_super_method", ObjectPackage.TRUE, null),
                    new Case("a_private_method", ObjectPackage.FALSE, null),
                    new Case("a_private_super_method", ObjectPackage.FALSE, null),
                    new Case(
                        "unknown_method",
                        null,
                        ObjectPackage.newNoMethodError(context.receiver, "unknown_method")));

                for (Case testCase : tests) {
                    Result r = call(() -> ObjectPackage.send(context, testCase.method()));

                    if (!deepEqual(testCase.expectedError(), r.err())) {
                        fail("Expected err to equal\n" + testCase.expectedError() + "\n\tgot\n" + r.err());
                    }

                    if (!deepEqual(testCase.expectedResult(), r.result())) {
                        fail("Expected result to equal\n" + testCase.expectedResult() + "\n\tgot\n" + r.result());
                    }
                }
            }));
    }

    // go: object.TestAddMethod
    @org.junit.jupiter.api.Order(75)
    @TestFactory
    Stream<DynamicTest> TestAddMethod() {
        return Stream.of(
            dynamicTest("vanilla object", () -> {
                testRubyObject context = send_testObject("");
                Function fn = send_fn();

                RubyObject newContext = ObjectPackage.addMethod(context, "foo", fn);

                assertTrue(
                    newContext.class_().methods().get("foo").isPresent(), "Expected object to have method foo");
            }),
            dynamicTest("module object", () -> {
                Module_ context = new Module_();
                context.name = "A";
                context.class_ = ObjectPackage.newEigenclass(ObjectPackage.moduleClass, new HashMap<>());
                Function fn = send_fn();

                RubyObject newContext = ObjectPackage.addMethod(context, "foo", fn);

                Module_ module = assertInstanceOf(Module_.class, newContext, "Expected returned object to be a Module");

                assertTrue(module.class_().methods().get("foo").isPresent(), "Expected object to have method foo");
            }),
            dynamicTest("class object", () -> {
                class_ context = new class_();
                context.name = "A";
                context.instanceMethods = ObjectPackage.newMethodSet(new HashMap<>());
                Function fn = send_fn();

                RubyObject newContext = ObjectPackage.addMethod(context, "foo", fn);

                class_ cls = assertInstanceOf(class_.class, newContext, "Expected returned object to be a class");

                assertTrue(cls.methods().get("foo").isPresent(), "Expected object to have method foo");
            }),
            dynamicTest("extended object", () -> {
                extendedObject context = new extendedObject();
                context.rubyObject = send_testObject("");
                context.class_ = send_barEigenclass();
                Function fn = send_fn();

                RubyObject newContext = ObjectPackage.addMethod(context, "foo", fn);

                assertTrue(
                    newContext.class_().methods().get("foo").isPresent(), "Expected object to have method foo");
                assertTrue(
                    newContext.class_().methods().get("bar").isPresent(), "Expected object to have method bar");
            }),
            dynamicTest("vanilla self object", () -> {
                testRubyObject vanillaObject = send_testObject("main");
                Self context = module_self(vanillaObject, "");
                Function fn = send_fn();

                RubyObject newContext = ObjectPackage.addMethod(context, "foo", fn);

                assertTrue(
                    newContext.class_().methods().get("foo").isPresent(), "Expected object to have method foo");

                Self returnedSelf = assertInstanceOf(Self.class, newContext, "Expected returned object to be self");

                assertSame(context, returnedSelf, "Expected input and return context to be the same");

                RubyObject extendedRubyObject =
                    assertInstanceOf(extendedObject.class, returnedSelf.rubyObject).rubyObject;

                assertDeepEqual(vanillaObject, extendedRubyObject);
            }),
            dynamicTest("extended self object", () -> {
                extendedObject ext = new extendedObject();
                ext.rubyObject = send_testObject("");
                ext.class_ = send_barEigenclass();
                Self context = module_self(ext, "main");
                Function fn = send_fn();

                RubyObject newContext = ObjectPackage.addMethod(context, "foo", fn);

                assertTrue(
                    newContext.class_().methods().get("foo").isPresent(), "Expected object to have method foo");
                assertTrue(
                    newContext.class_().methods().get("bar").isPresent(), "Expected object to have method bar");

                Self returnedSelf = assertInstanceOf(Self.class, newContext, "Expected returned object to be self");

                assertSame(context, returnedSelf, "Expected input and return context to be the same");
            }));
    }

}
