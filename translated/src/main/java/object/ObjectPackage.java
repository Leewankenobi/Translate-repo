package object;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Package-level declarations of Go package object. */
public final class ObjectPackage {
    private ObjectPackage() {}

    // go: object.EIGENCLASS_OBJ
    public static final String EIGENCLASS_OBJ = "EIGENCLASS";

    // go: object.FUNCTION_OBJ
    public static final String FUNCTION_OBJ = "FUNCTION";

    // go: object.RETURN_VALUE_OBJ
    public static final String RETURN_VALUE_OBJ = "RETURN_VALUE";

    // go: object.BASIC_OBJECT_OBJ
    public static final String BASIC_OBJECT_OBJ = "BASIC_OBJECT";

    // go: object.OBJECT_OBJ
    public static final String OBJECT_OBJ = "OBJECT";

    // go: object.CLASS_OBJ
    public static final String CLASS_OBJ = "CLASS";

    // go: object.CLASS_INSTANCE_OBJ
    public static final String CLASS_INSTANCE_OBJ = "CLASS";

    // go: object.ARRAY_OBJ
    public static final String ARRAY_OBJ = "ARRAY";

    // go: object.HASH_OBJ
    public static final String HASH_OBJ = "HASH";

    // go: object.INTEGER_OBJ
    public static final String INTEGER_OBJ = "INTEGER";

    // go: object.STRING_OBJ
    public static final String STRING_OBJ = "STRING";

    // go: object.SYMBOL_OBJ
    public static final String SYMBOL_OBJ = "SYMBOL";

    // go: object.BOOLEAN_OBJ
    public static final String BOOLEAN_OBJ = "BOOLEAN";

    // go: object.NIL_OBJ
    public static final String NIL_OBJ = "NIL";

    // go: object.NIL_CLASS_OBJ
    public static final String NIL_CLASS_OBJ = "NIL_CLASS";

    // go: object.EXCEPTION_OBJ
    public static final String EXCEPTION_OBJ = "EXCEPTION";

    // go: object.MODULE_OBJ
    public static final String MODULE_OBJ = "MODULE";

    // go: object.SELF
    public static final String SELF = "SELF";

    /** PUBLIC_METHOD declares that a method is visible from the outside of an object. */
    // go: object.PUBLIC_METHOD
    public static final int PUBLIC_METHOD = 0;

    /** PROTECTED_METHOD declares that a method is not visible from the outside of an object but to all of its decendents. */
    // go: object.PROTECTED_METHOD
    public static final int PROTECTED_METHOD = PUBLIC_METHOD + 1;

    /** PRIVATE_METHOD declares that a method is not visible from the outside of an object and not to all of its decendents. */
    // go: object.PRIVATE_METHOD
    public static final int PRIVATE_METHOD = PROTECTED_METHOD + 1;

    // go: object.arrayClassMethods
    static Map<String, RubyMethod> arrayClassMethods = new HashMap<>();

    // go: object.arrayMethods
    static Map<String, RubyMethod> arrayMethods = buildArrayMethods();

    // go: object.basicObjectClassMethods
    static Map<String, RubyMethod> basicObjectClassMethods = new HashMap<>();

    // go: object.basicObjectMethods
    static Map<String, RubyMethod> basicObjectMethods = buildBasicObjectMethods();

    // go: object.TRUE
    public static RubyObject TRUE = buildTRUE();

    // go: object.FALSE
    public static RubyObject FALSE = buildFALSE();

    // go: object.booleanTrueMethods
    static Map<String, RubyMethod> booleanTrueMethods = buildBooleanTrueMethods();

    // go: object.booleanFalseMethods
    static Map<String, RubyMethod> booleanFalseMethods = buildBooleanFalseMethods();

    // go: object.notInstantiatable
    static BuilderFunc notInstantiatable = (c, args) -> { throw new Error("TODO: object.notInstantiatable"); };

    // go: object.defaultBuilder
    static BuilderFunc defaultBuilder = (c, args) -> { throw new Error("TODO: object.defaultBuilder"); };

    // go: object.classClassMethods
    static Map<String, RubyMethod> classClassMethods = new HashMap<>();

    // go: object.comparableMethodSet
    static Map<String, RubyMethod> comparableMethodSet = new HashMap<>();

    // go: object.classes
    static Environment classes = buildClasses();

    // go: object.mainObj
    static Object_ mainObj = new Object_();

    // go: object.exceptionClassMethods
    static Map<String, RubyMethod> exceptionClassMethods = buildExceptionClassMethods();

    // go: object.exceptionMethods
    static Map<String, RubyMethod> exceptionMethods = buildExceptionMethods();

    // go: object.fileClassMethods
    static Map<String, RubyMethod> fileClassMethods = buildFileClassMethods();

    // go: object.fileMethods
    static Map<String, RubyMethod> fileMethods = new HashMap<>();

    // go: object.hashClassMethods
    static Map<String, RubyMethod> hashClassMethods = new HashMap<>();

    // go: object.hashMethods
    static Map<String, RubyMethod> hashMethods = new HashMap<>();

    // go: object.integerClassMethods
    static Map<String, RubyMethod> integerClassMethods = new HashMap<>();

    // go: object.moduleMethods
    static Map<String, RubyMethod> moduleMethods = buildModuleMethods();

    // go: object.moduleClass
    static RubyClassObject moduleClass = buildModuleClass();

    // go: object.comparableModule
    static Module_ comparableModule = buildComparableModule();

    // go: object.NIL
    public static RubyObject NIL = new nilObject();

    // go: object.classInstanceMethods
    static Map<String, RubyMethod> classInstanceMethods = buildClassInstanceMethods();

    // go: object.classClass
    static RubyClassObject classClass = buildClassClass();

    // go: object.basicObjectClass
    static RubyClassObject basicObjectClass = buildBasicObjectClass();

    // go: object.integerMethods
    static Map<String, RubyMethod> integerMethods = buildIntegerMethods();

    // go: object.kernelMethodSet
    static Map<String, RubyMethod> kernelMethodSet = buildKernelMethodSet();

    // go: object.kernelModule
    static Module_ kernelModule = buildKernelModule();

    // go: object.nilClassMethods
    static Map<String, RubyMethod> nilClassMethods = new HashMap<>();

    // go: object.nilMethods
    static Map<String, RubyMethod> nilMethods = buildNilMethods();

    // go: object.objectClassMethods
    static Map<String, RubyMethod> objectClassMethods = new HashMap<>();

    // go: object.objectMethods
    static Map<String, RubyMethod> objectMethods = new HashMap<>();

    // go: object.objectClass
    static mixin objectClass = buildObjectClass();

    // go: object.arrayClass
    static RubyClassObject arrayClass = buildArrayClass();

    // go: object.trueClass
    static RubyClassObject trueClass = buildTrueClass();

    // go: object.falseClass
    static RubyClassObject falseClass = buildFalseClass();

    // go: object.mainObject
    static extendedObject mainObject = buildMainObject();

    // go: object.exceptionClass
    static RubyClassObject exceptionClass = buildExceptionClass();

    // go: object.standardErrorClass
    static RubyClassObject standardErrorClass = buildStandardErrorClass();

    // go: object.runtimeErrorClass
    static RubyClassObject runtimeErrorClass = buildRuntimeErrorClass();

    // go: object.zeroDivisionErrorClass
    static RubyClassObject zeroDivisionErrorClass = buildZeroDivisionErrorClass();

    // go: object.argumentErrorClass
    static RubyClassObject argumentErrorClass = buildArgumentErrorClass();

    // go: object.nameErrorClass
    static RubyClassObject nameErrorClass = buildNameErrorClass();

    // go: object.noMethodErrorClass
    static RubyClassObject noMethodErrorClass = buildNoMethodErrorClass();

    // go: object.typeErrorClass
    static RubyClassObject typeErrorClass = buildTypeErrorClass();

    // go: object.scriptErrorClass
    static RubyClassObject scriptErrorClass = buildScriptErrorClass();

    // go: object.loadErrorClass
    static RubyClassObject loadErrorClass = buildLoadErrorClass();

    // go: object.syntaxErrorClass
    static RubyClassObject syntaxErrorClass = buildSyntaxErrorClass();

    // go: object.notImplementedErrorClass
    static RubyClassObject notImplementedErrorClass = buildNotImplementedErrorClass();

    // go: object.localJumpErrorClass
    static RubyClassObject localJumpErrorClass = buildLocalJumpErrorClass();

    // go: object.fileClass
    static RubyClassObject fileClass = buildFileClass();

    // go: object.hashClass
    static RubyClassObject hashClass = buildHashClass();

    // go: object.integerClass
    static RubyClassObject integerClass = buildIntegerClass();

    // go: object.nilClass
    static RubyClassObject nilClass = buildNilClass();

    // go: object.procClassMethods
    static Map<String, RubyMethod> procClassMethods = new HashMap<>();

    // go: object.procMethods
    static Map<String, RubyMethod> procMethods = new HashMap<>();

    // go: object.procClass
    static RubyClassObject procClass = buildProcClass();

    // go: object.stringClassMethods
    static Map<String, RubyMethod> stringClassMethods = new HashMap<>();

    // go: object.stringMethods
    static Map<String, RubyMethod> stringMethods = buildStringMethods();

    // go: object.stringClass
    static RubyClassObject stringClass = buildStringClass();

    // go: object.symbolClassMethods
    static Map<String, RubyMethod> symbolClassMethods = new HashMap<>();

    // go: object.symbolMethods
    static Map<String, RubyMethod> symbolMethods = buildSymbolMethods();

    // go: object.symbolClass
    static RubyClassObject symbolClass = buildSymbolClass();

    private static Map<String, RubyMethod> buildArrayMethods() {
        throw new Error("TODO: object.arrayMethods");
    }

    private static Map<String, RubyMethod> buildBasicObjectMethods() {
        throw new Error("TODO: object.basicObjectMethods");
    }

    private static RubyObject buildTRUE() {
        Boolean_ b = new Boolean_();
        b.value = true;
        return b;
    }

    private static RubyObject buildFALSE() {
        Boolean_ b = new Boolean_();
        b.value = false;
        return b;
    }

    private static Map<String, RubyMethod> buildBooleanTrueMethods() {
        throw new Error("TODO: object.booleanTrueMethods");
    }

    private static Map<String, RubyMethod> buildBooleanFalseMethods() {
        throw new Error("TODO: object.booleanFalseMethods");
    }

    private static Environment buildClasses() {
        throw new Error("TODO: object.classes");
    }

    private static Map<String, RubyMethod> buildExceptionClassMethods() {
        throw new Error("TODO: object.exceptionClassMethods");
    }

    private static Map<String, RubyMethod> buildExceptionMethods() {
        throw new Error("TODO: object.exceptionMethods");
    }

    private static Map<String, RubyMethod> buildFileClassMethods() {
        throw new Error("TODO: object.fileClassMethods");
    }

    private static Map<String, RubyMethod> buildModuleMethods() {
        throw new Error("TODO: object.moduleMethods");
    }

    private static RubyClassObject buildModuleClass() {
        throw new Error("TODO: object.moduleClass");
    }

    private static Module_ buildComparableModule() {
        throw new Error("TODO: object.comparableModule");
    }

    private static Map<String, RubyMethod> buildClassInstanceMethods() {
        throw new Error("TODO: object.classInstanceMethods");
    }

    private static RubyClassObject buildClassClass() {
        throw new Error("TODO: object.classClass");
    }

    private static RubyClassObject buildBasicObjectClass() {
        throw new Error("TODO: object.basicObjectClass");
    }

    private static Map<String, RubyMethod> buildIntegerMethods() {
        throw new Error("TODO: object.integerMethods");
    }

    private static Map<String, RubyMethod> buildKernelMethodSet() {
        throw new Error("TODO: object.kernelMethodSet");
    }

    private static Module_ buildKernelModule() {
        throw new Error("TODO: object.kernelModule");
    }

    private static Map<String, RubyMethod> buildNilMethods() {
        throw new Error("TODO: object.nilMethods");
    }

    private static mixin buildObjectClass() {
        throw new Error("TODO: object.objectClass");
    }

    private static RubyClassObject buildArrayClass() {
        throw new Error("TODO: object.arrayClass");
    }

    private static RubyClassObject buildTrueClass() {
        throw new Error("TODO: object.trueClass");
    }

    private static RubyClassObject buildFalseClass() {
        throw new Error("TODO: object.falseClass");
    }

    private static extendedObject buildMainObject() {
        throw new Error("TODO: object.mainObject");
    }

    private static RubyClassObject buildExceptionClass() {
        throw new Error("TODO: object.exceptionClass");
    }

    private static RubyClassObject buildStandardErrorClass() {
        throw new Error("TODO: object.standardErrorClass");
    }

    private static RubyClassObject buildRuntimeErrorClass() {
        throw new Error("TODO: object.runtimeErrorClass");
    }

    private static RubyClassObject buildZeroDivisionErrorClass() {
        throw new Error("TODO: object.zeroDivisionErrorClass");
    }

    private static RubyClassObject buildArgumentErrorClass() {
        throw new Error("TODO: object.argumentErrorClass");
    }

    private static RubyClassObject buildNameErrorClass() {
        throw new Error("TODO: object.nameErrorClass");
    }

    private static RubyClassObject buildNoMethodErrorClass() {
        throw new Error("TODO: object.noMethodErrorClass");
    }

    private static RubyClassObject buildTypeErrorClass() {
        throw new Error("TODO: object.typeErrorClass");
    }

    private static RubyClassObject buildScriptErrorClass() {
        throw new Error("TODO: object.scriptErrorClass");
    }

    private static RubyClassObject buildLoadErrorClass() {
        throw new Error("TODO: object.loadErrorClass");
    }

    private static RubyClassObject buildSyntaxErrorClass() {
        throw new Error("TODO: object.syntaxErrorClass");
    }

    private static RubyClassObject buildNotImplementedErrorClass() {
        throw new Error("TODO: object.notImplementedErrorClass");
    }

    private static RubyClassObject buildLocalJumpErrorClass() {
        throw new Error("TODO: object.localJumpErrorClass");
    }

    private static RubyClassObject buildFileClass() {
        throw new Error("TODO: object.fileClass");
    }

    private static RubyClassObject buildHashClass() {
        throw new Error("TODO: object.hashClass");
    }

    private static RubyClassObject buildIntegerClass() {
        throw new Error("TODO: object.integerClass");
    }

    private static RubyClassObject buildNilClass() {
        throw new Error("TODO: object.nilClass");
    }

    private static RubyClassObject buildProcClass() {
        throw new Error("TODO: object.procClass");
    }

    private static Map<String, RubyMethod> buildStringMethods() {
        throw new Error("TODO: object.stringMethods");
    }

    private static RubyClassObject buildStringClass() {
        throw new Error("TODO: object.stringClass");
    }

    private static Map<String, RubyMethod> buildSymbolMethods() {
        throw new Error("TODO: object.symbolMethods");
    }

    private static RubyClassObject buildSymbolClass() {
        throw new Error("TODO: object.symbolClass");
    }

    // go: object.init#object/array.go:16
    private static void init_array() {
        throw new Error("TODO: object.init#object/array.go:16");
    }

    // go: object.init#object/basic_object.go:15
    private static void init_basic_object() {
        throw new Error("TODO: object.init#object/basic_object.go:15");
    }

    // go: object.init#object/boolean.go:14
    private static void init_boolean() {
        throw new Error("TODO: object.init#object/boolean.go:14");
    }

    // go: object.init#object/class.go:22
    private static void init_class() {
        throw new Error("TODO: object.init#object/class.go:22");
    }

    // go: object.init#object/comparable.go:5
    private static void init_comparable() {
        throw new Error("TODO: object.init#object/comparable.go:5");
    }

    // go: object.init#object/exception.go:128
    private static void init_exception() {
        throw new Error("TODO: object.init#object/exception.go:128");
    }

    // go: object.init#object/file.go:17
    private static void init_file() {
        throw new Error("TODO: object.init#object/file.go:17");
    }

    // go: object.init#object/hash.go:19
    private static void init_hash() {
        throw new Error("TODO: object.init#object/hash.go:19");
    }

    // go: object.init#object/integer.go:9
    private static void init_integer() {
        throw new Error("TODO: object.init#object/integer.go:9");
    }

    // go: object.init#object/kernel.go:18
    private static void init_kernel() {
        throw new Error("TODO: object.init#object/kernel.go:18");
    }

    // go: object.init#object/module.go:18
    private static void init_module() {
        throw new Error("TODO: object.init#object/module.go:18");
    }

    // go: object.init#object/nil.go:11
    private static void init_nil() {
        throw new Error("TODO: object.init#object/nil.go:11");
    }

    // go: object.init#object/object.go:13
    private static void init_object() {
        throw new Error("TODO: object.init#object/object.go:13");
    }

    // go: object.init#object/proc.go:17
    private static void init_proc() {
        throw new Error("TODO: object.init#object/proc.go:17");
    }

    // go: object.init#object/string.go:18
    private static void init_string() {
        throw new Error("TODO: object.init#object/string.go:18");
    }

    // go: object.init#object/symbol.go:15
    private static void init_symbol() {
        throw new Error("TODO: object.init#object/symbol.go:15");
    }

    static {
        init_array();
        init_basic_object();
        init_boolean();
        init_class();
        init_comparable();
        init_exception();
        init_file();
        init_hash();
        init_integer();
        init_kernel();
        init_module();
        init_nil();
        init_object();
        init_proc();
        init_string();
        init_symbol();
    }

    // go: object.NewArray
    public static Array newArray(RubyObject... elements) {
        throw new Error("TODO: object.NewArray");
    }

    // go: object.arrayPush
    static RubyObject arrayPush(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.arrayPush");
    }

    // go: object.arrayUnshift
    static RubyObject arrayUnshift(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.arrayUnshift");
    }

    // go: object.basicObjectMethodMissing
    static RubyObject basicObjectMethodMissing(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.basicObjectMethodMissing");
    }

    // go: object.basicObjectInitialize
    static RubyObject basicObjectInitialize(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.basicObjectInitialize");
    }

    // go: object.booleanEq
    static RubyObject booleanEq(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.booleanEq");
    }

    // go: object.booleanNeq
    static RubyObject booleanNeq(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.booleanNeq");
    }

    // go: object.NewCallContext
    public static CallContext newCallContext(Environment env, RubyObject receiver) {
        throw new Error("TODO: object.NewCallContext");
    }

    // go: object.NewClass
    public static RubyClassObject newClass(String name, RubyClass superClass, Environment env) {
        throw new Error("TODO: object.NewClass");
    }

    // go: object.newClass
    static class_ newClass_(String name, RubyClass superClass, Map<String, RubyMethod> instanceMethods, Map<String, RubyMethod> classMethods, BuilderFunc builder) {
        throw new Error("TODO: object.newClass");
    }

    // go: object.newClassWithEnv
    static class_ newClassWithEnv(String name, RubyClass superClass, Map<String, RubyMethod> instanceMethods, Map<String, RubyMethod> classMethods, BuilderFunc builder, Environment env) {
        throw new Error("TODO: object.newClassWithEnv");
    }

    // go: object.classSuperclass
    static RubyObject classSuperclass(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.classSuperclass");
    }

    // go: object.classNew
    static RubyObject classNew(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.classNew");
    }

    // go: object.classInitialize
    static RubyObject classInitialize(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.classInitialize");
    }

    // go: object.newEigenclass
    static eigenclass newEigenclass(RubyClass wrappedClass, Map<String, RubyMethod> methods) {
        throw new Error("TODO: object.newEigenclass");
    }

    // go: object.NewMainEnvironment
    public static Environment newMainEnvironment() {
        throw new Error("TODO: object.NewMainEnvironment");
    }

    // go: object.NewEnclosedEnvironment
    public static Environment newEnclosedEnvironment(Environment outer) {
        throw new Error("TODO: object.NewEnclosedEnvironment");
    }

    // go: object.NewEnvironment
    public static Environment newEnvironment() {
        throw new Error("TODO: object.NewEnvironment");
    }

    // go: object.WithScopedLocalVariables
    public static Environment withScopedLocalVariables(Environment e) {
        throw new Error("TODO: object.WithScopedLocalVariables");
    }

    // go: object.EnvStat
    public static Optional<EnvEntryInfo> envStat(Environment env, RubyObject obj) {
        throw new Error("TODO: object.EnvStat");
    }

    // go: object.formatException
    static String formatException(RubyObject exception, String message) {
        throw new Error("TODO: object.formatException");
    }

    // go: object.NewException
    public static Exception_ newException(String message, Object... args) {
        throw new Error("TODO: object.NewException");
    }

    // go: object.exceptionInitialize
    static RubyObject exceptionInitialize(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.exceptionInitialize");
    }

    // go: object.exceptionClassException
    static RubyObject exceptionClassException(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.exceptionClassException");
    }

    // go: object.exceptionException
    static RubyObject exceptionException(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.exceptionException");
    }

    // go: object.exceptionToS
    static RubyObject exceptionToS(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.exceptionToS");
    }

    // go: object.NewStandardError
    public static StandardError newStandardError(String message) {
        throw new Error("TODO: object.NewStandardError");
    }

    // go: object.NewRuntimeError
    public static RuntimeError newRuntimeError(String format, Object... args) {
        throw new Error("TODO: object.NewRuntimeError");
    }

    // go: object.NewZeroDivisionError
    public static ZeroDivisionError newZeroDivisionError() {
        throw new Error("TODO: object.NewZeroDivisionError");
    }

    // go: object.NewWrongNumberOfArgumentsError
    public static ArgumentError newWrongNumberOfArgumentsError(int expected, int actual) {
        throw new Error("TODO: object.NewWrongNumberOfArgumentsError");
    }

    // go: object.NewArgumentError
    public static ArgumentError newArgumentError(String format, Object... args) {
        throw new Error("TODO: object.NewArgumentError");
    }

    // go: object.NewUninitializedConstantNameError
    public static NameError newUninitializedConstantNameError(String name) {
        throw new Error("TODO: object.NewUninitializedConstantNameError");
    }

    // go: object.NewUndefinedLocalVariableOrMethodNameError
    public static NameError newUndefinedLocalVariableOrMethodNameError(RubyObject context, String name) {
        throw new Error("TODO: object.NewUndefinedLocalVariableOrMethodNameError");
    }

    // go: object.NewNoMethodError
    public static NoMethodError newNoMethodError(RubyObject context, String method) {
        throw new Error("TODO: object.NewNoMethodError");
    }

    // go: object.NewPrivateNoMethodError
    public static NoMethodError newPrivateNoMethodError(RubyObject context, String method) {
        throw new Error("TODO: object.NewPrivateNoMethodError");
    }

    // go: object.NewWrongArgumentTypeError
    public static TypeError newWrongArgumentTypeError(RubyObject expected, RubyObject actual) {
        throw new Error("TODO: object.NewWrongArgumentTypeError");
    }

    // go: object.NewCoercionTypeError
    public static TypeError newCoercionTypeError(RubyObject expected, RubyObject actual) {
        throw new Error("TODO: object.NewCoercionTypeError");
    }

    // go: object.NewImplicitConversionTypeError
    public static TypeError newImplicitConversionTypeError(RubyObject expected, RubyObject actual) {
        throw new Error("TODO: object.NewImplicitConversionTypeError");
    }

    // go: object.NewTypeError
    public static TypeError newTypeError(String message) {
        throw new Error("TODO: object.NewTypeError");
    }

    // go: object.NewScriptError
    public static ScriptError newScriptError(String format, Object... args) {
        throw new Error("TODO: object.NewScriptError");
    }

    // go: object.NewNoSuchFileLoadError
    public static LoadError newNoSuchFileLoadError(String filepath) {
        throw new Error("TODO: object.NewNoSuchFileLoadError");
    }

    // go: object.NewSyntaxError
    public static SyntaxError newSyntaxError(Throwable syntaxError) {
        throw new Error("TODO: object.NewSyntaxError");
    }

    // go: object.NewNotImplementedError
    public static NotImplementedError newNotImplementedError(String format, Object... args) {
        throw new Error("TODO: object.NewNotImplementedError");
    }

    // go: object.NewNoBlockGivenLocalJumpError
    public static LocalJumpError newNoBlockGivenLocalJumpError() {
        throw new Error("TODO: object.NewNoBlockGivenLocalJumpError");
    }

    // go: object.fileExpandPath
    static RubyObject fileExpandPath(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.fileExpandPath");
    }

    // go: object.fileDirname
    static RubyObject fileDirname(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.fileDirname");
    }

    // go: object.hash
    static hashKey hash(RubyObject obj) {
        throw new Error("TODO: object.hash");
    }

    // go: object.NewInteger
    public static Integer_ newInteger(long value) {
        throw new Error("TODO: object.NewInteger");
    }

    // go: object.integerDiv
    static RubyObject integerDiv(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.integerDiv");
    }

    // go: object.integerMul
    static RubyObject integerMul(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.integerMul");
    }

    // go: object.integerAdd
    static RubyObject integerAdd(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.integerAdd");
    }

    // go: object.integerSub
    static RubyObject integerSub(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.integerSub");
    }

    // go: object.integerModulo
    static RubyObject integerModulo(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.integerModulo");
    }

    // go: object.integerLt
    static RubyObject integerLt(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.integerLt");
    }

    // go: object.integerGt
    static RubyObject integerGt(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.integerGt");
    }

    // go: object.integerEq
    static RubyObject integerEq(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.integerEq");
    }

    // go: object.integerNeq
    static RubyObject integerNeq(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.integerNeq");
    }

    // go: object.integerSpaceship
    static RubyObject integerSpaceship(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.integerSpaceship");
    }

    // go: object.integerGte
    static RubyObject integerGte(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.integerGte");
    }

    // go: object.integerLte
    static RubyObject integerLte(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.integerLte");
    }

    // go: object.getMethods
    static Array getMethods(RubyClass class_, int visibility, boolean addSuperMethods) {
        throw new Error("TODO: object.getMethods");
    }

    // go: object.kernelToS
    static RubyObject kernelToS(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.kernelToS");
    }

    // go: object.kernelPuts
    static RubyObject kernelPuts(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.kernelPuts");
    }

    // go: object.kernelMethods
    static RubyObject kernelMethods(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.kernelMethods");
    }

    // go: object.kernelPublicMethods
    static RubyObject kernelPublicMethods(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.kernelPublicMethods");
    }

    // go: object.kernelProtectedMethods
    static RubyObject kernelProtectedMethods(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.kernelProtectedMethods");
    }

    // go: object.kernelPrivateMethods
    static RubyObject kernelPrivateMethods(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.kernelPrivateMethods");
    }

    // go: object.kernelIsNil
    static RubyObject kernelIsNil(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.kernelIsNil");
    }

    // go: object.kernelClass
    static RubyObject kernelClass(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.kernelClass");
    }

    // go: object.kernelRequire
    static RubyObject kernelRequire(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.kernelRequire");
    }

    // go: object.kernelExtend
    static RubyObject kernelExtend(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.kernelExtend");
    }

    // go: object.kernelBlockGiven
    static RubyObject kernelBlockGiven(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.kernelBlockGiven");
    }

    // go: object.kernelTap
    static RubyObject kernelTap(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.kernelTap");
    }

    // go: object.kernelRaise
    static RubyObject kernelRaise(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.kernelRaise");
    }

    // go: object.withArity
    static RubyMethod withArity(int arity, RubyMethod fn) {
        throw new Error("TODO: object.withArity");
    }

    // go: object.publicMethod
    static RubyMethod publicMethod(MethodFunc fn) {
        throw new Error("TODO: object.publicMethod");
    }

    // go: object.protectedMethod
    static RubyMethod protectedMethod(MethodFunc fn) {
        throw new Error("TODO: object.protectedMethod");
    }

    // go: object.privateMethod
    static RubyMethod privateMethod(MethodFunc fn) {
        throw new Error("TODO: object.privateMethod");
    }

    // go: object.NewMethodSet
    public static SettableMethodSet newMethodSet(Map<String, RubyMethod> methods) {
        throw new Error("TODO: object.NewMethodSet");
    }

    // go: object.newMixin
    static mixin newMixin(RubyClassObject class_, Module_... modules) {
        throw new Error("TODO: object.newMixin");
    }

    // go: object.NewModule
    public static Module_ newModule(String name, Environment outerEnv) {
        throw new Error("TODO: object.NewModule");
    }

    // go: object.newModule
    static Module_ newModule_(String name, Map<String, RubyMethod> methods, Environment outerEnv) {
        throw new Error("TODO: object.newModule");
    }

    // go: object.moduleToS
    static RubyObject moduleToS(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.moduleToS");
    }

    // go: object.moduleAncestors
    static RubyObject moduleAncestors(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.moduleAncestors");
    }

    // go: object.moduleIncludedModules
    static RubyObject moduleIncludedModules(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.moduleIncludedModules");
    }

    // go: object.modulePublicInstanceMethods
    static RubyObject modulePublicInstanceMethods(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.modulePublicInstanceMethods");
    }

    // go: object.moduleProtectedInstanceMethods
    static RubyObject moduleProtectedInstanceMethods(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.moduleProtectedInstanceMethods");
    }

    // go: object.modulePrivateInstanceMethods
    static RubyObject modulePrivateInstanceMethods(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.modulePrivateInstanceMethods");
    }

    // go: object.moduleInclude
    static RubyObject moduleInclude(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.moduleInclude");
    }

    // go: object.moduleAppendFeatures
    static RubyObject moduleAppendFeatures(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.moduleAppendFeatures");
    }

    // go: object.nilIsNil
    static RubyObject nilIsNil(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.nilIsNil");
    }

    // go: object.extractBlockFromArgs
    static extractBlockFromArgsResult extractBlockFromArgs(List<RubyObject> args) {
        throw new Error("TODO: object.extractBlockFromArgs");
    }

    // go: object.Send
    public static RubyObject send(CallContext context, String method, RubyObject... args) {
        throw new Error("TODO: object.Send");
    }

    // go: object.AddMethod
    public static RubyObject addMethod(RubyObject context, String methodName, Function method) {
        throw new Error("TODO: object.AddMethod");
    }

    // go: object.methodMissing
    static RubyObject methodMissing(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.methodMissing");
    }

    // go: object.stringify
    static String stringify(RubyObject obj) {
        throw new Error("TODO: object.stringify");
    }

    // go: object.stringInitialize
    static RubyObject stringInitialize(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.stringInitialize");
    }

    // go: object.stringToS
    static RubyObject stringToS(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.stringToS");
    }

    // go: object.stringAdd
    static RubyObject stringAdd(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.stringAdd");
    }

    // go: object.symbolToS
    static RubyObject symbolToS(CallContext context, RubyObject... args) {
        throw new Error("TODO: object.symbolToS");
    }
}
