package object;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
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
    static BuilderFunc notInstantiatable = (c, args) -> {
        throw newNoMethodError(c, "new");
    };

    // go: object.defaultBuilder
    static BuilderFunc defaultBuilder = (c, args) -> {
        classInstance instance = new classInstance();
        instance.class_ = c;
        return instance;
    };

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

    // go+: object.arrayMethods
    private static Map<String, RubyMethod> buildArrayMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("push", publicMethod(ObjectPackage::arrayPush));
        m.put("unshift", publicMethod(ObjectPackage::arrayUnshift));
        return m;
    }

    // go+: object.basicObjectMethods
    private static Map<String, RubyMethod> buildBasicObjectMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("initialize", privateMethod(ObjectPackage::basicObjectInitialize));
        m.put("method_missing", privateMethod(ObjectPackage::basicObjectMethodMissing));
        return m;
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

    // go+: object.booleanTrueMethods
    private static Map<String, RubyMethod> buildBooleanTrueMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("==", withArity(1, publicMethod(ObjectPackage::booleanEq)));
        m.put("!=", withArity(1, publicMethod(ObjectPackage::booleanNeq)));
        return m;
    }

    // go+: object.booleanFalseMethods
    private static Map<String, RubyMethod> buildBooleanFalseMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("==", withArity(1, publicMethod(ObjectPackage::booleanEq)));
        m.put("!=", withArity(1, publicMethod(ObjectPackage::booleanNeq)));
        return m;
    }

    // go+: object.classes
    private static Environment buildClasses() {
        return newEnvironment();
    }

    // go+: object.exceptionClassMethods
    private static Map<String, RubyMethod> buildExceptionClassMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("exception", publicMethod(ObjectPackage::exceptionClassException));
        return m;
    }

    // go+: object.exceptionMethods
    private static Map<String, RubyMethod> buildExceptionMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("initialize", privateMethod(ObjectPackage::exceptionInitialize));
        m.put("exception", publicMethod(ObjectPackage::exceptionException));
        m.put("to_s", withArity(0, publicMethod(ObjectPackage::exceptionToS)));
        return m;
    }

    // go+: object.fileClassMethods
    private static Map<String, RubyMethod> buildFileClassMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("expand_path", publicMethod(ObjectPackage::fileExpandPath));
        m.put("dirname", publicMethod(ObjectPackage::fileDirname));
        return m;
    }

    // go+: object.moduleMethods
    private static Map<String, RubyMethod> buildModuleMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("ancestors", withArity(0, publicMethod(ObjectPackage::moduleAncestors)));
        m.put("included_modules", withArity(0, publicMethod(ObjectPackage::moduleIncludedModules)));
        m.put("instance_methods", publicMethod(ObjectPackage::modulePublicInstanceMethods));
        m.put("public_instance_methods", publicMethod(ObjectPackage::modulePublicInstanceMethods));
        m.put("protected_instance_methods", publicMethod(ObjectPackage::moduleProtectedInstanceMethods));
        m.put("private_instance_methods", publicMethod(ObjectPackage::modulePrivateInstanceMethods));
        m.put("include", publicMethod(ObjectPackage::moduleInclude));
        m.put("append_features", withArity(1, privateMethod(ObjectPackage::moduleAppendFeatures)));
        m.put("to_s", withArity(0, publicMethod(ObjectPackage::moduleToS)));
        m.put("inspect", withArity(0, publicMethod(ObjectPackage::moduleToS)));
        return m;
    }

    // go+: object.moduleClass
    private static RubyClassObject buildModuleClass() {
        class_ c = new class_();
        c.name = "Module";
        c.instanceMethods = newMethodSet(moduleMethods);
        c.builder = (cls, args) -> new Module_();
        return c;
    }

    // go+: object.comparableModule
    private static Module_ buildComparableModule() {
        return newModule_("Comparable", comparableMethodSet, null);
    }

    // go+: object.classInstanceMethods
    private static Map<String, RubyMethod> buildClassInstanceMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("superclass", withArity(0, publicMethod(ObjectPackage::classSuperclass)));
        m.put("new", publicMethod(ObjectPackage::classNew));
        m.put("initialize", privateMethod(ObjectPackage::classInitialize));
        return m;
    }

    // go+: object.classClass
    private static RubyClassObject buildClassClass() {
        class_ c = new class_();
        c.name = "Class";
        c.superClass = moduleClass;
        c.instanceMethods = newMethodSet(classInstanceMethods);
        c.builder = defaultBuilder;
        return c;
    }

    // go+: object.basicObjectClass
    private static RubyClassObject buildBasicObjectClass() {
        return newClass_(
                "BasicObject",
                null,
                basicObjectMethods,
                basicObjectClassMethods,
                (c, args) -> new basicObject());
    }

    // go+: object.integerMethods
    private static Map<String, RubyMethod> buildIntegerMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("div", withArity(1, publicMethod(ObjectPackage::integerDiv)));
        m.put("/", withArity(1, publicMethod(ObjectPackage::integerDiv)));
        m.put("*", withArity(1, publicMethod(ObjectPackage::integerMul)));
        m.put("+", withArity(1, publicMethod(ObjectPackage::integerAdd)));
        m.put("-", withArity(1, publicMethod(ObjectPackage::integerSub)));
        m.put("%", withArity(1, publicMethod(ObjectPackage::integerModulo)));
        m.put("<", withArity(1, publicMethod(ObjectPackage::integerLt)));
        m.put(">", withArity(1, publicMethod(ObjectPackage::integerGt)));
        m.put("==", withArity(1, publicMethod(ObjectPackage::integerEq)));
        m.put("!=", withArity(1, publicMethod(ObjectPackage::integerNeq)));
        m.put(">=", withArity(1, publicMethod(ObjectPackage::integerGte)));
        m.put("<=", withArity(1, publicMethod(ObjectPackage::integerLte)));
        m.put("<=>", withArity(1, publicMethod(ObjectPackage::integerSpaceship)));
        return m;
    }

    // go+: object.kernelMethodSet
    private static Map<String, RubyMethod> buildKernelMethodSet() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("to_s", withArity(0, publicMethod(ObjectPackage::kernelToS)));
        m.put("nil?", withArity(0, publicMethod(ObjectPackage::kernelIsNil)));
        m.put("methods", publicMethod(ObjectPackage::kernelMethods));
        m.put("public_methods", publicMethod(ObjectPackage::kernelPublicMethods));
        m.put("protected_methods", publicMethod(ObjectPackage::kernelProtectedMethods));
        m.put("private_methods", publicMethod(ObjectPackage::kernelPrivateMethods));
        m.put("class", withArity(0, publicMethod(ObjectPackage::kernelClass)));
        m.put("puts", privateMethod(ObjectPackage::kernelPuts));
        m.put("require", withArity(1, privateMethod(ObjectPackage::kernelRequire)));
        m.put("extend", publicMethod(ObjectPackage::kernelExtend));
        m.put("block_given?", withArity(0, privateMethod(ObjectPackage::kernelBlockGiven)));
        m.put("tap", publicMethod(ObjectPackage::kernelTap));
        m.put("raise", privateMethod(ObjectPackage::kernelRaise));
        return m;
    }

    // go+: object.kernelModule
    private static Module_ buildKernelModule() {
        return newModule_("Kernel", kernelMethodSet, null);
    }

    // go+: object.nilMethods
    private static Map<String, RubyMethod> buildNilMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("nil?", withArity(0, publicMethod(ObjectPackage::nilIsNil)));
        return m;
    }

    // go+: object.objectClass
    private static mixin buildObjectClass() {
        return newMixin(
                newClass_("Object", basicObjectClass, objectMethods, objectClassMethods, (c, args) -> new Object_()),
                kernelModule);
    }

    // go+: object.arrayClass
    private static RubyClassObject buildArrayClass() {
        return newClass_("Array", objectClass, arrayMethods, arrayClassMethods, (c, args) -> newArray(args));
    }

    // go+: object.trueClass
    private static RubyClassObject buildTrueClass() {
        return newClass_("TrueClass", objectClass, booleanTrueMethods, null, notInstantiatable);
    }

    // go+: object.falseClass
    private static RubyClassObject buildFalseClass() {
        return newClass_("FalseClass", objectClass, booleanFalseMethods, null, notInstantiatable);
    }

    // go+: object.mainObject
    private static extendedObject buildMainObject() {
        extendedObject o = new extendedObject();
        o.rubyObject = mainObj;
        o.class_ = newEigenclass((RubyClassObject) mainObj.class_(), new HashMap<>());
        o.environment = newEnvironment();
        return o;
    }

    // go+: object.exceptionClass
    private static RubyClassObject buildExceptionClass() {
        return newClass_("Exception", objectClass, exceptionMethods, exceptionClassMethods, (c, args) -> {
            Exception_ e = new Exception_();
            e.message = c.name();
            return e;
        });
    }

    // go+: object.standardErrorClass
    private static RubyClassObject buildStandardErrorClass() {
        return newClass_("StandardError", exceptionClass, null, null, (c, args) -> {
            StandardError e = new StandardError();
            e.message = c.name();
            return e;
        });
    }

    // go+: object.runtimeErrorClass
    private static RubyClassObject buildRuntimeErrorClass() {
        return newClass_("RuntimeError", standardErrorClass, null, null, (c, args) -> {
            RuntimeError e = new RuntimeError();
            e.message = c.name();
            return e;
        });
    }

    // go+: object.zeroDivisionErrorClass
    private static RubyClassObject buildZeroDivisionErrorClass() {
        return newClass_("ZeroDivisionError", standardErrorClass, null, null, (c, args) -> {
            ZeroDivisionError e = new ZeroDivisionError();
            e.message = c.name();
            return e;
        });
    }

    // go+: object.argumentErrorClass
    private static RubyClassObject buildArgumentErrorClass() {
        return newClass_("ArgumentError", standardErrorClass, null, null, (c, args) -> {
            ArgumentError e = new ArgumentError();
            e.message = c.name();
            return e;
        });
    }

    // go+: object.nameErrorClass
    private static RubyClassObject buildNameErrorClass() {
        return newClass_("NameError", standardErrorClass, null, null, (c, args) -> {
            NameError e = new NameError();
            e.message = c.name();
            return e;
        });
    }

    // go+: object.noMethodErrorClass
    private static RubyClassObject buildNoMethodErrorClass() {
        return newClass_("NoMethodError", nameErrorClass, null, null, (c, args) -> {
            NoMethodError e = new NoMethodError();
            e.message = c.name();
            return e;
        });
    }

    // go+: object.typeErrorClass
    private static RubyClassObject buildTypeErrorClass() {
        return newClass_("TypeError", standardErrorClass, null, null, (c, args) -> {
            TypeError e = new TypeError();
            e.message = c.name();
            return e;
        });
    }

    // go+: object.scriptErrorClass
    private static RubyClassObject buildScriptErrorClass() {
        return newClass_("ScriptError", exceptionClass, null, null, (c, args) -> {
            ScriptError e = new ScriptError();
            e.message = c.name();
            return e;
        });
    }

    // go+: object.loadErrorClass
    private static RubyClassObject buildLoadErrorClass() {
        return newClass_("LoadError", scriptErrorClass, null, null, (c, args) -> {
            LoadError e = new LoadError();
            e.message = c.name();
            return e;
        });
    }

    // go+: object.syntaxErrorClass
    private static RubyClassObject buildSyntaxErrorClass() {
        return newClass_("SyntaxError", scriptErrorClass, null, null, (c, args) -> {
            SyntaxError e = new SyntaxError();
            e.message = c.name();
            return e;
        });
    }

    // go+: object.notImplementedErrorClass
    private static RubyClassObject buildNotImplementedErrorClass() {
        return newClass_("NotImplementedError", scriptErrorClass, null, null, (c, args) -> {
            NotImplementedError e = new NotImplementedError();
            e.message = c.name();
            return e;
        });
    }

    // go+: object.localJumpErrorClass
    private static RubyClassObject buildLocalJumpErrorClass() {
        return newClass_("LocalJumpError", standardErrorClass, null, null, (c, args) -> {
            LocalJumpError e = new LocalJumpError();
            e.message = c.name();
            return e;
        });
    }

    // go+: object.fileClass
    private static RubyClassObject buildFileClass() {
        return newClass_("File", objectClass, fileMethods, fileClassMethods, (c, args) -> {
            File f = new File();
            f.map = new HashMap<>();
            return f;
        });
    }

    // go+: object.hashClass
    private static RubyClassObject buildHashClass() {
        return newClass_("Hash", objectClass, hashMethods, hashClassMethods, (c, args) -> {
            Hash h = new Hash();
            h.hashMap = new HashMap<>();
            return h;
        });
    }

    // go+: object.integerClass
    private static RubyClassObject buildIntegerClass() {
        return newClass_("Integer", objectClass, integerMethods, integerClassMethods, notInstantiatable);
    }

    // go+: object.nilClass
    private static RubyClassObject buildNilClass() {
        return newClass_("NilClass", objectClass, nilMethods, nilClassMethods, notInstantiatable);
    }

    // go+: object.procClass
    private static RubyClassObject buildProcClass() {
        return newClass_("Proc", objectClass, procMethods, procClassMethods, (c, args) -> new Proc());
    }

    // go+: object.stringMethods
    private static Map<String, RubyMethod> buildStringMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("initialize", privateMethod(ObjectPackage::stringInitialize));
        m.put("to_s", withArity(0, publicMethod(ObjectPackage::stringToS)));
        m.put("+", withArity(1, publicMethod(ObjectPackage::stringAdd)));
        return m;
    }

    // go+: object.stringClass
    private static RubyClassObject buildStringClass() {
        return newClass_("String", objectClass, stringMethods, stringClassMethods, (c, args) -> new String_());
    }

    // go+: object.symbolMethods
    private static Map<String, RubyMethod> buildSymbolMethods() {
        Map<String, RubyMethod> m = new HashMap<>();
        m.put("to_s", withArity(0, publicMethod(ObjectPackage::symbolToS)));
        return m;
    }

    // go+: object.symbolClass
    private static RubyClassObject buildSymbolClass() {
        return newClass_("Symbol", objectClass, symbolMethods, symbolClassMethods, (c, args) -> new Symbol());
    }

    // go: object.init#object/array.go:16
    private static void init_array() {
        classes.set("Array", arrayClass);
    }

    // go: object.init#object/basic_object.go:15
    private static void init_basic_object() {
        classes.set("BasicObject", basicObjectClass);
    }

    // go: object.init#object/boolean.go:14
    private static void init_boolean() {
        classes.set("TrueClass", trueClass);
        classes.set("FalseClass", falseClass);
    }

    // go: object.init#object/class.go:22
    private static void init_class() {
        ((class_) classClass).class_ = newEigenclass(moduleClass.class_(), classClassMethods);
        classes.set("Class", classClass);
    }

    // go: object.init#object/comparable.go:5
    private static void init_comparable() {
        classes.set("Comparable", comparableModule);
    }

    // go: object.init#object/exception.go:128
    private static void init_exception() {
        classes.set("Exception", exceptionClass);
        classes.set("StandardError", standardErrorClass);
        classes.set("ZeroDivisionError", zeroDivisionErrorClass);
        classes.set("ArgumentError", argumentErrorClass);
        classes.set("NameError", nameErrorClass);
        classes.set("NoMethodError", noMethodErrorClass);
        classes.set("TypeError", typeErrorClass);
        classes.set("ScriptError", scriptErrorClass);
        classes.set("LoadError", loadErrorClass);
        classes.set("SyntaxError", syntaxErrorClass);
        classes.set("NotImplementedError", notImplementedErrorClass);
    }

    // go: object.init#object/file.go:17
    private static void init_file() {
        classes.set("File", fileClass);
    }

    // go: object.init#object/hash.go:19
    private static void init_hash() {
        classes.set("Hash", hashClass);
    }

    // go: object.init#object/integer.go:9
    private static void init_integer() {
        classes.set("Integer", integerClass);
    }

    // go: object.init#object/kernel.go:18
    private static void init_kernel() {
        classes.set("Kernel", kernelModule);
    }

    // go: object.init#object/module.go:18
    private static void init_module() {
        ((class_) moduleClass).superClass = objectClass;
        classes.set("Module", moduleClass);
    }

    // go: object.init#object/nil.go:11
    private static void init_nil() {
        classes.set("NilClass", nilClass);
    }

    // go: object.init#object/object.go:13
    private static void init_object() {
        classes.set("Object", objectClass);
    }

    // go: object.init#object/proc.go:17
    private static void init_proc() {
        classes.set("Proc", procClass);
    }

    // go: object.init#object/string.go:18
    private static void init_string() {
        classes.set("String", stringClass);
    }

    // go: object.init#object/symbol.go:15
    private static void init_symbol() {
        classes.set("Symbol", symbolClass);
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
        Array arr = new Array();
        arr.elements = new ArrayList<>(elements.length);
        for (RubyObject elem : elements) {
            arr.elements.add(elem);
        }
        return arr;
    }

    // go: object.arrayPush
    static RubyObject arrayPush(CallContext context, RubyObject... args) {
        Array array = context.receiver() instanceof Array a ? a : null;
        // a nil slice in Go behaves like an empty one
        List<RubyObject> elements = array.elements == null ? new ArrayList<>() : new ArrayList<>(array.elements);
        elements.addAll(Arrays.asList(args));
        array.elements = elements;
        return array;
    }

    // go: object.arrayUnshift
    static RubyObject arrayUnshift(CallContext context, RubyObject... args) {
        Array array = context.receiver() instanceof Array a ? a : null;
        List<RubyObject> elements = new ArrayList<>(Arrays.asList(args));
        if (array.elements != null) {
            elements.addAll(array.elements);
        }
        array.elements = elements;
        return array;
    }

    // go: object.basicObjectMethodMissing
    static RubyObject basicObjectMethodMissing(CallContext context, RubyObject... args) {
        if (args.length < 1) {
            throw newWrongNumberOfArgumentsError(1, 0);
        }
        if (!(args[0] instanceof Symbol method)) {
            // Go passes a typed nil *Symbol; a fresh Symbol stands in so the type name is "Symbol".
            throw newImplicitConversionTypeError(new Symbol(), args[0]);
        }
        throw newNoMethodError(context.receiver(), method.value);
    }

    // go: object.basicObjectInitialize
    static RubyObject basicObjectInitialize(CallContext context, RubyObject... args) {
        return context.receiver();
    }

    // go: object.booleanEq
    static RubyObject booleanEq(CallContext context, RubyObject... args) {
        Boolean_ b = (Boolean_) context.receiver();
        if (!(args[0] instanceof Boolean_ right)) {
            return FALSE;
        }
        if (b.value == right.value) {
            return TRUE;
        }
        return FALSE;
    }

    // go: object.booleanNeq
    static RubyObject booleanNeq(CallContext context, RubyObject... args) {
        Boolean_ b = (Boolean_) context.receiver();
        if (!(args[0] instanceof Boolean_ right)) {
            return TRUE;
        }
        if (b.value != right.value) {
            return TRUE;
        }
        return FALSE;
    }

    // go: object.NewCallContext
    public static CallContext newCallContext(Environment env, RubyObject receiver) {
        callContext_ c = new callContext_();
        c.env = env;
        c.eval = (node, e) -> {
            throw new RuntimeException("No eval present");
        };
        c.receiver = receiver;
        return c;
    }

    // go: object.NewClass
    public static RubyClassObject newClass(String name, RubyClass superClass, Environment env) {
        Map<String, RubyMethod> instanceMethods = new HashMap<>();
        Map<String, RubyMethod> classMethods = new HashMap<>();
        return newClassWithEnv(name, superClass, instanceMethods, classMethods, defaultBuilder, env);
    }

    // go: object.newClass
    static class_ newClass_(String name, RubyClass superClass, Map<String, RubyMethod> instanceMethods, Map<String, RubyMethod> classMethods, BuilderFunc builder) {
        return newClassWithEnv(name, superClass, instanceMethods, classMethods, builder, null);
    }

    // go: object.newClassWithEnv
    static class_ newClassWithEnv(String name, RubyClass superClass, Map<String, RubyMethod> instanceMethods, Map<String, RubyMethod> classMethods, BuilderFunc builder, Environment env) {
        RubyClass superclassClass = classClass;
        if (superClass != null) {
            superclassClass = ((RubyClassObject) superClass).class_();
        }
        class_ c = new class_();
        c.name = name;
        c.superClass = superClass;
        c.instanceMethods = newMethodSet(instanceMethods);
        c.class_ = newEigenclass(superclassClass, classMethods);
        c.builder = builder;
        c.environment = newEnclosedEnvironment(env);
        return c;
    }

    // go: object.classSuperclass
    static RubyObject classSuperclass(CallContext context, RubyObject... args) {
        RubyClass class_ = (RubyClass) context.receiver();
        RubyClass superclass = class_.superClass();
        if (superclass == null) {
            return NIL;
        }
        if (superclass instanceof mixin m) {
            return m.rubyClassObject;
        }
        return (RubyObject) superclass;
    }

    // go: object.classNew
    static RubyObject classNew(CallContext context, RubyObject... args) {
        RubyClassObject classObject = (RubyClassObject) context.receiver();
        RubyObject instance = classObject.new_(args);
        Self self = new Self();
        self.rubyObject = instance;
        self.name = classObject.inspect();
        callContext_ callContext = new callContext_();
        callContext.receiver = self;
        callContext.env = context.env();
        callContext.eval = context::eval;
        send(callContext, "initialize", args);

        return self.rubyObject;
    }

    // go: object.classInitialize
    static RubyObject classInitialize(CallContext context, RubyObject... args) {
        return context.receiver();
    }

    // go: object.newEigenclass
    static eigenclass newEigenclass(RubyClass wrappedClass, Map<String, RubyMethod> methods) {
        eigenclass e = new eigenclass();
        e.methods = newMethodSet(methods);
        e.wrappedClass = wrappedClass;
        e.environment = newEnvironment();
        return e;
    }

    // go: object.NewMainEnvironment
    public static Environment newMainEnvironment() {
        Array loadPath = newArray();
        Environment env = classes.clone();
        Self self = new Self();
        self.rubyObject = mainObject;
        self.name = "main";
        env.set("self", self);
        env.setGlobal("$LOADED_FEATURES", newArray());
        env.setGlobal("$:", loadPath);
        env.setGlobal("$LOAD_PATH", loadPath);
        return env;
    }

    // go: object.NewEnclosedEnvironment
    public static Environment newEnclosedEnvironment(Environment outer) {
        environment_ env = new environment_();
        env.store = new HashMap<>();
        env.outer = null;
        env.outer = outer;
        return env;
    }

    // go: object.NewEnvironment
    public static Environment newEnvironment() {
        environment_ env = new environment_();
        env.store = new HashMap<>();
        env.outer = null;
        return env;
    }

    // go: object.WithScopedLocalVariables
    public static Environment withScopedLocalVariables(Environment e) {
        localVariableGuard guard = new localVariableGuard();
        guard.environment = e;
        environment_ locals = new environment_();
        locals.store = new HashMap<>();
        guard.localVariables = locals;
        return guard;
    }

    // go: object.EnvStat
    public static Optional<EnvEntryInfo> envStat(Environment env, RubyObject obj) {
        for (Map.Entry<String, RubyObject> entry : env.getAll().entrySet()) {
            if (entry.getValue() == obj) {
                envEntryInfo_ info = new envEntryInfo_();
                info.name = entry.getKey();
                info.env = env;
                return Optional.of(info);
            }
        }

        Environment outer = env.outer();
        if (outer == null) {
            return Optional.empty();
        }

        return envStat(outer, obj);
    }

    // go: object.formatException
    static String formatException(RubyObject exception, String message) {
        return String.format("%s: %s", goTypeName(exception), message);
    }

    /** Go's {@code reflect.TypeOf(x).Elem().Name()}: the Java class name without the collision suffix {@code _}. */
    private static String goTypeName(Object value) {
        String n = value.getClass().getSimpleName();
        return n.endsWith("_") ? n.substring(0, n.length() - 1) : n;
    }

    // go: object.NewException
    public static Exception_ newException(String message, Object... args) {
        Exception_ e = new Exception_();
        e.message = String.format(message, args);
        return e;
    }

    // go: object.exceptionInitialize
    static RubyObject exceptionInitialize(CallContext context, RubyObject... args) {
        RubyObject receiver = context.receiver();
        if (receiver instanceof Self self) {
            receiver = self.rubyObject;
        }
        String message = receiver.class_().name();
        if (args.length == 1) {
            message = stringify(args[0]);
        }
        if (receiver instanceof exception exc) {
            exc.setErrorMessage(message);
        }
        return receiver;
    }

    // go: object.exceptionClassException
    static RubyObject exceptionClassException(CallContext context, RubyObject... args) {
        RubyObject receiver = context.receiver();
        RubyClass class_ = null;
        if (receiver instanceof RubyClass c) {
            class_ = c;
            try {
                receiver = class_.new_();
            } catch (RuntimeException ignored) {
                // Go ignores the error: receiver stays nil
                receiver = null;
            }
        }
        if (class_ == null) {
            class_ = receiver.class_();
        }
        String message = class_.name();
        if (args.length == 1) {
            message = stringify(args[0]);
        }
        if (receiver instanceof exception exc) {
            String msg = exc.error();
            if (!msg.equals(message)) {
                exc.setErrorMessage(message);
            }
        }
        return receiver;
    }

    // go: object.exceptionException
    static RubyObject exceptionException(CallContext context, RubyObject... args) {
        RubyObject receiver = context.receiver();
        if (args.length == 0) {
            return receiver;
        }
        String oldMessage = "";
        if (receiver instanceof exception err) {
            oldMessage = err.error();
        }
        String message = stringify(args[0]);

        if (!oldMessage.equals(message)) {
            RubyClass class_ = receiver.class_();
            RubyObject exc = class_.new_();
            if (exc instanceof exception e) {
                e.setErrorMessage(message);
            }
            return exc;
        }
        return receiver;
    }

    // go: object.exceptionToS
    static RubyObject exceptionToS(CallContext context, RubyObject... args) {
        RubyObject receiver = context.receiver();
        if (receiver instanceof exception err) {
            String_ s = new String_();
            s.value = err.error();
            return s;
        }
        return null;
    }

    // go: object.NewStandardError
    public static StandardError newStandardError(String message) {
        StandardError e = new StandardError();
        e.message = message;
        return e;
    }

    // go: object.NewRuntimeError
    public static RuntimeError newRuntimeError(String format, Object... args) {
        RuntimeError e = new RuntimeError();
        e.message = String.format(format, args);
        return e;
    }

    // go: object.NewZeroDivisionError
    public static ZeroDivisionError newZeroDivisionError() {
        ZeroDivisionError e = new ZeroDivisionError();
        e.message = "divided by 0";
        return e;
    }

    // go: object.NewWrongNumberOfArgumentsError
    public static ArgumentError newWrongNumberOfArgumentsError(int expected, int actual) {
        ArgumentError e = new ArgumentError();
        e.message = String.format("wrong number of arguments (given %d, expected %d)", actual, expected);
        return e;
    }

    // go: object.NewArgumentError
    public static ArgumentError newArgumentError(String format, Object... args) {
        ArgumentError e = new ArgumentError();
        e.message = String.format(format, args);
        return e;
    }

    // go: object.NewUninitializedConstantNameError
    public static NameError newUninitializedConstantNameError(String name) {
        NameError e = new NameError();
        e.message = String.format("uninitialized constant %s", name);
        return e;
    }

    // go: object.NewUndefinedLocalVariableOrMethodNameError
    public static NameError newUndefinedLocalVariableOrMethodNameError(RubyObject context, String name) {
        NameError e = new NameError();
        e.message = String.format(
                "undefined local variable or method `%s' for %s:%s",
                name,
                context.inspect(),
                ((RubyObject) context.class_()).inspect());
        return e;
    }

    // go: object.NewNoMethodError
    public static NoMethodError newNoMethodError(RubyObject context, String method) {
        NoMethodError e = new NoMethodError();
        e.message = String.format(
                "undefined method `%s' for %s:%s",
                method,
                context.inspect(),
                ((RubyObject) context.class_()).inspect());
        return e;
    }

    // go: object.NewPrivateNoMethodError
    public static NoMethodError newPrivateNoMethodError(RubyObject context, String method) {
        NoMethodError e = new NoMethodError();
        e.message = String.format(
                "private method `%s' called for %s:%s",
                method,
                context.inspect(),
                ((RubyObject) context.class_()).inspect());
        return e;
    }

    // go: object.NewWrongArgumentTypeError
    public static TypeError newWrongArgumentTypeError(RubyObject expected, RubyObject actual) {
        TypeError e = new TypeError();
        e.message = String.format(
                "wrong argument type %s (expected %s)", goTypeName(actual), goTypeName(expected));
        return e;
    }

    // go: object.NewCoercionTypeError
    public static TypeError newCoercionTypeError(RubyObject expected, RubyObject actual) {
        TypeError e = new TypeError();
        e.message = String.format(
                "%s can't be coerced into %s", goTypeName(actual), goTypeName(expected));
        return e;
    }

    // go: object.NewImplicitConversionTypeError
    public static TypeError newImplicitConversionTypeError(RubyObject expected, RubyObject actual) {
        TypeError e = new TypeError();
        e.message = String.format(
                "no implicit conversion of %s into %s", goTypeName(actual), goTypeName(expected));
        return e;
    }

    // go: object.NewTypeError
    public static TypeError newTypeError(String message) {
        TypeError e = new TypeError();
        e.message = message;
        return e;
    }

    // go: object.NewScriptError
    public static ScriptError newScriptError(String format, Object... args) {
        ScriptError e = new ScriptError();
        e.message = String.format(format, args);
        return e;
    }

    // go: object.NewNoSuchFileLoadError
    public static LoadError newNoSuchFileLoadError(String filepath) {
        LoadError e = new LoadError();
        e.message = String.format("cannot load such file -- %s", filepath);
        return e;
    }

    // go: object.NewSyntaxError
    public static SyntaxError newSyntaxError(Throwable syntaxError) {
        // Go's syntaxError.Error(): error types of this translation return their message from toString()
        String text;
        if (syntaxError instanceof parser.Errors || syntaxError instanceof exception) {
            text = syntaxError.toString();
        } else {
            text = syntaxError.getMessage() != null ? syntaxError.getMessage() : syntaxError.toString();
        }
        SyntaxError e = new SyntaxError();
        e.message = String.format("syntax error, %s", text);
        e.err = syntaxError;
        return e;
    }

    // go: object.NewNotImplementedError
    public static NotImplementedError newNotImplementedError(String format, Object... args) {
        NotImplementedError e = new NotImplementedError();
        e.message = String.format(format, args);
        return e;
    }

    // go: object.NewNoBlockGivenLocalJumpError
    public static LocalJumpError newNoBlockGivenLocalJumpError() {
        LocalJumpError e = new LocalJumpError();
        e.message = "no block given (yield)";
        return e;
    }

    // go: object.fileExpandPath
    static RubyObject fileExpandPath(CallContext context, RubyObject... args) {
        switch (args.length) {
            case 1: {
                if (!(args[0] instanceof String_ str)) {
                    // Go passes a typed nil *String; a fresh String_ stands in so the type name is "String".
                    throw newImplicitConversionTypeError(new String_(), args[0]);
                }
                String path;
                try {
                    path = java.nio.file.Path.of(str.value).toAbsolutePath().normalize().toString();
                } catch (RuntimeException e) {
                    throw newNotImplementedError("Cannot determine working directory");
                }
                String_ result = new String_();
                result.value = path;
                return result;
            }
            case 2: {
                if (!(args[0] instanceof String_ filename)) {
                    throw newImplicitConversionTypeError(new String_(), args[0]);
                }
                if (!(args[1] instanceof String_ dirname)) {
                    throw newImplicitConversionTypeError(filename, args[0]);
                }
                // note: the original author was unsure this is the wanted behaviour
                String abs;
                try {
                    abs = java.nio.file.Path.of(dirname.value, filename.value)
                            .toAbsolutePath()
                            .normalize()
                            .toString();
                } catch (RuntimeException e) {
                    throw newNotImplementedError(e.getMessage());
                }
                String_ result = new String_();
                result.value = abs;
                return result;
            }
            default:
                throw newWrongNumberOfArgumentsError(1, args.length);
        }
    }

    // go: object.fileDirname
    static RubyObject fileDirname(CallContext context, RubyObject... args) {
        if (args.length != 1) {
            throw newWrongNumberOfArgumentsError(1, args.length);
        }
        if (!(args[0] instanceof String_ filename)) {
            throw newImplicitConversionTypeError(new String_(), args[0]);
        }

        // filepath.Dir: everything up to the last separator, cleaned; "." if empty.
        String value = filename.value;
        String dir = value.substring(0, value.lastIndexOf('/') + 1);
        String dirname = dir.isEmpty() ? "." : java.nio.file.Path.of(dir).normalize().toString();
        if (dirname.isEmpty()) {
            dirname = ".";
        }

        String_ result = new String_();
        result.value = dirname;
        return result;
    }

    // go: object.hash
    static hashKey hash(RubyObject obj) {
        if (obj instanceof hashable h) {
            return h.hashKey();
        }
        // Go formats the pointer with %p; Java has no addresses, so identity hash is used instead.
        String pointer = "0x" + Long.toHexString(System.identityHashCode(obj));
        long hash = 0xcbf29ce484222325L; // FNV-1a 64
        for (byte b : pointer.getBytes(StandardCharsets.UTF_8)) {
            hash ^= (b & 0xffL);
            hash *= 0x100000001b3L;
        }
        return new hashKey(obj.type(), hash);
    }

    // go: object.NewInteger
    public static Integer_ newInteger(long value) {
        Integer_ i = new Integer_();
        i.value = value;
        return i;
    }

    // go: object.integerDiv
    static RubyObject integerDiv(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ divisor)) {
            throw newCoercionTypeError(args[0], i);
        }
        if (divisor.value == 0) {
            throw newZeroDivisionError();
        }
        return newInteger(i.value / divisor.value);
    }

    // go: object.integerMul
    static RubyObject integerMul(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ factor)) {
            throw newCoercionTypeError(args[0], i);
        }
        return newInteger(i.value * factor.value);
    }

    // go: object.integerAdd
    static RubyObject integerAdd(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ add)) {
            throw newCoercionTypeError(args[0], i);
        }
        return newInteger(i.value + add.value);
    }

    // go: object.integerSub
    static RubyObject integerSub(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ sub)) {
            throw newCoercionTypeError(args[0], i);
        }
        return newInteger(i.value - sub.value);
    }

    // go: object.integerModulo
    static RubyObject integerModulo(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ mod)) {
            throw newCoercionTypeError(args[0], i);
        }
        return newInteger(i.value % mod.value);
    }

    // go: object.integerLt
    static RubyObject integerLt(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ right)) {
            throw newArgumentError(
                    "comparison of Integer with %s failed", ((RubyObject) args[0].class_()).inspect());
        }
        return i.value < right.value ? TRUE : FALSE;
    }

    // go: object.integerGt
    static RubyObject integerGt(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ right)) {
            throw newArgumentError(
                    "comparison of Integer with %s failed", ((RubyObject) args[0].class_()).inspect());
        }
        return i.value > right.value ? TRUE : FALSE;
    }

    // go: object.integerEq
    static RubyObject integerEq(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ right)) {
            throw newArgumentError(
                    "comparison of Integer with %s failed", ((RubyObject) args[0].class_()).inspect());
        }
        return i.value == right.value ? TRUE : FALSE;
    }

    // go: object.integerNeq
    static RubyObject integerNeq(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ right)) {
            throw newArgumentError(
                    "comparison of Integer with %s failed", ((RubyObject) args[0].class_()).inspect());
        }
        return i.value != right.value ? TRUE : FALSE;
    }

    // go: object.integerSpaceship
    static RubyObject integerSpaceship(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ right)) {
            return NIL;
        }
        return newInteger(Long.compare(i.value, right.value));
    }

    // go: object.integerGte
    static RubyObject integerGte(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ right)) {
            throw newArgumentError(
                    "comparison of Integer with %s failed", ((RubyObject) args[0].class_()).inspect());
        }
        return i.value >= right.value ? TRUE : FALSE;
    }

    // go: object.integerLte
    static RubyObject integerLte(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ right)) {
            throw newArgumentError(
                    "comparison of Integer with %s failed", ((RubyObject) args[0].class_()).inspect());
        }
        return i.value <= right.value ? TRUE : FALSE;
    }

    // go: object.getMethods
    static Array getMethods(RubyClass class_, int visibility, boolean addSuperMethods) {
        List<RubyObject> methodSymbols = null;
        while (class_ != null) {
            Map<String, RubyMethod> methods = class_.methods().getAll();
            for (Map.Entry<String, RubyMethod> entry : methods.entrySet()) {
                if (entry.getValue().visibility() == visibility) {
                    if (methodSymbols == null) {
                        methodSymbols = new ArrayList<>();
                    }
                    Symbol symbol = new Symbol();
                    symbol.value = entry.getKey();
                    methodSymbols.add(symbol);
                }
            }
            if (!addSuperMethods) {
                break;
            }
            class_ = class_.superClass();
        }

        Array result = new Array();
        result.elements = methodSymbols;
        return result;
    }

    // go: object.kernelToS
    static RubyObject kernelToS(CallContext context, RubyObject... args) {
        RubyObject receiver = context.receiver();
        if (receiver instanceof Self self) {
            receiver = self.rubyObject;
        }
        // Go formats the pointer with %p; Java has no addresses, so the identity hash is used instead.
        String val = "#<" + receiver.class_().name() + ":0x"
                + Long.toHexString(System.identityHashCode(receiver)) + ">";
        String_ result = new String_();
        result.value = val;
        return result;
    }

    // go: object.kernelPuts
    static RubyObject kernelPuts(CallContext context, RubyObject... args) {
        StringBuilder out = new StringBuilder();
        for (RubyObject arg : args) {
            out.append(arg.inspect());
        }
        System.out.println(out);
        return NIL;
    }

    // go: object.kernelMethods
    static RubyObject kernelMethods(CallContext context, RubyObject... args) {
        boolean showInstanceMethods = true;
        if (args.length == 1) {
            Boolean_ boolean_ = args[0] instanceof Boolean_ b ? b : (Boolean_) TRUE;
            showInstanceMethods = boolean_.value;
        }

        RubyObject receiver = context.receiver();
        RubyClass class_ = context.receiver().class_();

        extendedObject extended = receiver instanceof extendedObject e ? e : null;

        if (!showInstanceMethods && extended == null) {
            return new Array();
        }

        if (!showInstanceMethods) {
            class_ = extended.class_;
        }

        Array publicMethods = getMethods(class_, PUBLIC_METHOD, showInstanceMethods);
        Array protectedMethods = getMethods(class_, PROTECTED_METHOD, showInstanceMethods);
        Array result = new Array();
        if (publicMethods.elements != null || protectedMethods.elements != null) {
            result.elements = new ArrayList<>();
            if (publicMethods.elements != null) {
                result.elements.addAll(publicMethods.elements);
            }
            if (protectedMethods.elements != null) {
                result.elements.addAll(protectedMethods.elements);
            }
        }
        return result;
    }

    // go: object.kernelPublicMethods
    static RubyObject kernelPublicMethods(CallContext context, RubyObject... args) {
        boolean showSuperClassMethods = true;
        if (args.length == 1) {
            Boolean_ boolean_ = args[0] instanceof Boolean_ b ? b : (Boolean_) TRUE;
            showSuperClassMethods = boolean_.value;
        }
        RubyClass class_ = context.receiver().class_();
        return getMethods(class_, PUBLIC_METHOD, showSuperClassMethods);
    }

    // go: object.kernelProtectedMethods
    static RubyObject kernelProtectedMethods(CallContext context, RubyObject... args) {
        boolean showSuperClassMethods = true;
        if (args.length == 1) {
            Boolean_ boolean_ = args[0] instanceof Boolean_ b ? b : (Boolean_) TRUE;
            showSuperClassMethods = boolean_.value;
        }
        RubyClass class_ = context.receiver().class_();
        return getMethods(class_, PROTECTED_METHOD, showSuperClassMethods);
    }

    // go: object.kernelPrivateMethods
    static RubyObject kernelPrivateMethods(CallContext context, RubyObject... args) {
        boolean showSuperClassMethods = true;
        if (args.length == 1) {
            Boolean_ boolean_ = args[0] instanceof Boolean_ b ? b : (Boolean_) TRUE;
            showSuperClassMethods = boolean_.value;
        }
        RubyClass class_ = context.receiver().class_();
        return getMethods(class_, PRIVATE_METHOD, showSuperClassMethods);
    }

    // go: object.kernelIsNil
    static RubyObject kernelIsNil(CallContext context, RubyObject... args) {
        return FALSE;
    }

    // go: object.kernelClass
    static RubyObject kernelClass(CallContext context, RubyObject... args) {
        RubyObject receiver = context.receiver();
        if (receiver instanceof RubyClassObject) {
            return classClass;
        }
        return (RubyClassObject) receiver.class_();
    }

    // go: object.kernelRequire
    static RubyObject kernelRequire(CallContext context, RubyObject... args) {
        if (args.length != 1) {
            throw newWrongNumberOfArgumentsError(1, args.length);
        }
        if (!(args[0] instanceof String_ name)) {
            throw newImplicitConversionTypeError(new String_(), args[0]);
        }
        String filename = name.value;
        if (!filename.endsWith("rb")) {
            filename += ".rb";
        }
        String absolutePath = java.nio.file.Path.of(filename).toAbsolutePath().normalize().toString();
        RubyObject loadedFeatures = context.env().get("$LOADED_FEATURES").orElse(null);
        if (loadedFeatures == null) {
            loadedFeatures = newArray();
            context.env().setGlobal("$LOADED_FEATURES", loadedFeatures);
        }
        Array arr = loadedFeatures instanceof Array a ? a : newArray();
        boolean loaded = false;
        for (RubyObject feat : arr.elements) {
            if (feat.inspect().equals(absolutePath)) {
                loaded = true;
                break;
            }
        }
        if (loaded) {
            return FALSE;
        }

        // A read error other than "not exist" leaves the file empty in Go (the error is overwritten later).
        byte[] file = new byte[0];
        boolean notExist = false;
        try {
            file = java.nio.file.Files.readAllBytes(java.nio.file.Path.of(filename));
        } catch (java.nio.file.NoSuchFileException e) {
            notExist = true;
        } catch (java.io.IOException e) {
            // keep the empty file
        }
        if (notExist) {
            boolean found = false;
            RubyObject loadPath = context.env().get("$:").orElse(null);
            for (RubyObject p : ((Array) loadPath).elements) {
                String newPath = java.nio.file.Path.of(((String_) p).value, filename).normalize().toString();
                try {
                    file = java.nio.file.Files.readAllBytes(java.nio.file.Path.of(newPath));
                } catch (java.nio.file.NoSuchFileException e) {
                    continue;
                } catch (java.io.IOException e) {
                    file = new byte[0];
                }
                absolutePath = newPath;
                found = true;
                break;
            }
            if (!found) {
                throw newNoSuchFileLoadError(name.value);
            }
        }

        ast.Program prog;
        try {
            prog = parser.ParserPackage.parseFile(new go.token.FileSet(), absolutePath, file, 0);
        } catch (RuntimeException e) {
            throw newSyntaxError(e);
        }
        try {
            context.eval(prog, withScopedLocalVariables(context.env()));
        } catch (RuntimeException e) {
            // errors.WithMessage(err, "require")
            String text = e instanceof exception ex ? ex.error() : String.valueOf(e.getMessage());
            throw new RuntimeException("require: " + text, e);
        }
        String_ loadedFile = new String_();
        loadedFile.value = absolutePath;
        arr.elements.add(loadedFile);
        return TRUE;
    }

    // go: object.kernelExtend
    static RubyObject kernelExtend(CallContext context, RubyObject... args) {
        if (args.length == 0) {
            throw newWrongNumberOfArgumentsError(1, 0);
        }
        Module_[] modules = new Module_[args.length];
        for (int i = 0; i < args.length; i++) {
            if (!(args[i] instanceof Module_ module)) {
                throw newWrongArgumentTypeError(new Module_(), args[i]);
            }
            modules[i] = module;
        }
        extendedObject extended = new extendedObject();
        extended.rubyObject = context.receiver();
        extended.class_ = newEigenclass(
                newMixin((RubyClassObject) context.receiver().class_(), modules),
                new HashMap<>());
        EnvEntryInfo info = envStat(context.env(), context.receiver()).orElseThrow();
        info.env().set(info.name(), extended);
        return extended;
    }

    // go: object.kernelBlockGiven
    static RubyObject kernelBlockGiven(CallContext context, RubyObject... args) {
        Self self = context.receiver() instanceof Self s ? s : null;
        if (self.block == null) {
            return FALSE;
        }
        return TRUE;
    }

    // go: object.kernelTap
    static RubyObject kernelTap(CallContext context, RubyObject... args) {
        extractBlockFromArgsResult extracted = extractBlockFromArgs(Arrays.asList(args));
        if (!extracted.v2()) {
            throw newNoBlockGivenLocalJumpError();
        }
        if (!extracted.v1().isEmpty()) {
            throw newWrongNumberOfArgumentsError(0, 1);
        }
        extracted.v0().call(context, context.receiver());
        return context.receiver();
    }

    // go: object.kernelRaise
    static RubyObject kernelRaise(CallContext context, RubyObject... args) {
        if (args.length == 1) {
            if (args[0] instanceof String_ arg) {
                throw newRuntimeError(arg.value);
            }
            RubyObject exc;
            try {
                exc = send(newCallContext(context.env(), args[0]), "exception");
            } catch (RuntimeException e) {
                throw newTypeError("exception class/object expected");
            }
            if (exc instanceof RuntimeException excAsErr) {
                throw excAsErr;
            }
            return null;
        }
        throw newRuntimeError("");
    }

    // go: object.withArity
    static RubyMethod withArity(int arity, RubyMethod fn) {
        method m = new method();
        m.fn = (context, args) -> {
            if (args.length != arity) {
                throw newWrongNumberOfArgumentsError(arity, args.length);
            }
            return fn.call(context, args);
        };
        m.visibility = fn.visibility();
        return m;
    }

    // go: object.publicMethod
    static RubyMethod publicMethod(MethodFunc fn) {
        method m = new method();
        m.visibility = PUBLIC_METHOD;
        m.fn = fn;
        return m;
    }

    // go: object.protectedMethod
    static RubyMethod protectedMethod(MethodFunc fn) {
        method m = new method();
        m.visibility = PROTECTED_METHOD;
        m.fn = fn;
        return m;
    }

    // go: object.privateMethod
    static RubyMethod privateMethod(MethodFunc fn) {
        method m = new method();
        m.visibility = PRIVATE_METHOD;
        m.fn = fn;
        return m;
    }

    // go: object.NewMethodSet
    public static SettableMethodSet newMethodSet(Map<String, RubyMethod> methods) {
        methodSet_ set = new methodSet_();
        set.methods = methods;
        return set;
    }

    // go: object.newMixin
    static mixin newMixin(RubyClassObject class_, Module_... modules) {
        mixin m = new mixin();
        m.rubyClassObject = class_;
        m.modules = Arrays.asList(modules);
        return m;
    }

    // go: object.NewModule
    public static Module_ newModule(String name, Environment outerEnv) {
        Map<String, RubyMethod> methods = new HashMap<>();
        return newModule_(name, methods, outerEnv);
    }

    // go: object.newModule
    static Module_ newModule_(String name, Map<String, RubyMethod> methods, Environment outerEnv) {
        if (methods == null) {
            methods = new HashMap<>();
        }
        Module_ module = new Module_();
        module.name = name;
        module.class_ = newEigenclass(moduleClass, methods);
        module.environment = newEnclosedEnvironment(outerEnv);
        return module;
    }

    // go: object.moduleToS
    static RubyObject moduleToS(CallContext context, RubyObject... args) {
        RubyObject receiver = context.receiver();
        if (receiver instanceof Self self) {
            receiver = self.rubyObject;
        }
        if (receiver instanceof RubyClass class_ && !class_.name().isEmpty()) {
            String_ result = new String_();
            result.value = class_.name();
            return result;
        }
        // Go formats the pointer with %p; Java has no addresses, so the identity hash is used instead.
        String_ result = new String_();
        result.value = "#<" + receiver.class_().name() + ":0x"
                + Long.toHexString(System.identityHashCode(receiver)) + ">";
        return result;
    }

    // go: object.moduleAncestors
    static RubyObject moduleAncestors(CallContext context, RubyObject... args) {
        RubyClassObject class_ = (RubyClassObject) context.receiver();
        List<RubyObject> ancestors = new ArrayList<>();
        String_ first = new String_();
        first.value = class_.inspect();
        ancestors.add(first);

        if (class_ instanceof mixin mix) {
            for (Module_ m : mix.modules) {
                String_ name = new String_();
                name.value = m.name;
                ancestors.add(name);
            }
        }
        RubyClass superClass = class_.superClass();
        if (superClass != null) {
            CallContext callContext = newCallContext(context.env(), (RubyObject) superClass);
            Array superAncestors = (Array) moduleAncestors(callContext);
            if (superAncestors.elements != null) {
                ancestors.addAll(superAncestors.elements);
            }
        }
        Array result = new Array();
        result.elements = ancestors;
        return result;
    }

    // go: object.moduleIncludedModules
    static RubyObject moduleIncludedModules(CallContext context, RubyObject... args) {
        RubyClassObject class_ = (RubyClassObject) context.receiver();
        // A nil Go slice stays null until something is appended.
        List<RubyObject> includedModules = null;

        if (class_ instanceof mixin mix) {
            for (Module_ m : mix.modules) {
                if (includedModules == null) {
                    includedModules = new ArrayList<>();
                }
                String_ name = new String_();
                name.value = m.name;
                includedModules.add(name);
            }
        }

        RubyClass superClass = class_.superClass();
        if (superClass != null) {
            CallContext callContext = newCallContext(context.env(), (RubyObject) superClass);
            Array superIncluded = (Array) moduleIncludedModules(callContext);
            if (superIncluded.elements != null && !superIncluded.elements.isEmpty()) {
                if (includedModules == null) {
                    includedModules = new ArrayList<>();
                }
                includedModules.addAll(superIncluded.elements);
            }
        }

        Array result = new Array();
        result.elements = includedModules;
        return result;
    }

    // go: object.modulePublicInstanceMethods
    static RubyObject modulePublicInstanceMethods(CallContext context, RubyObject... args) {
        boolean showSuperClassInstanceMethods = true;
        if (args.length == 1) {
            Boolean_ boolean_ = args[0] instanceof Boolean_ b ? b : (Boolean_) TRUE;
            showSuperClassInstanceMethods = boolean_.value;
        }
        RubyClass class_ = (RubyClass) context.receiver();

        return getMethods(class_, PUBLIC_METHOD, showSuperClassInstanceMethods);
    }

    // go: object.moduleProtectedInstanceMethods
    static RubyObject moduleProtectedInstanceMethods(CallContext context, RubyObject... args) {
        boolean showSuperClassInstanceMethods = true;
        if (args.length == 1) {
            Boolean_ boolean_ = args[0] instanceof Boolean_ b ? b : (Boolean_) TRUE;
            showSuperClassInstanceMethods = boolean_.value;
        }
        RubyClass class_ = (RubyClass) context.receiver();

        return getMethods(class_, PROTECTED_METHOD, showSuperClassInstanceMethods);
    }

    // go: object.modulePrivateInstanceMethods
    static RubyObject modulePrivateInstanceMethods(CallContext context, RubyObject... args) {
        boolean showSuperClassInstanceMethods = true;
        if (args.length == 1) {
            Boolean_ boolean_ = args[0] instanceof Boolean_ b ? b : (Boolean_) TRUE;
            showSuperClassInstanceMethods = boolean_.value;
        }
        RubyClass class_ = (RubyClass) context.receiver();

        return getMethods(class_, PRIVATE_METHOD, showSuperClassInstanceMethods);
    }

    // go: object.moduleInclude
    static RubyObject moduleInclude(CallContext context, RubyObject... args) {
        if (args.length == 0) {
            throw newWrongNumberOfArgumentsError(1, 0);
        }
        List<RubyObject> modules = new ArrayList<>();
        for (RubyObject a : args) {
            if (!(a instanceof Module_ mod)) {
                throw newWrongArgumentTypeError(new Module_(), a);
            }
            modules.add(0, mod);
        }
        for (RubyObject m : modules) {
            send(context, "append_features", m);
        }
        return context.receiver();
    }

    // go: object.moduleAppendFeatures
    static RubyObject moduleAppendFeatures(CallContext context, RubyObject... args) {
        if (!(args[0] instanceof Module_ module)) {
            throw newWrongArgumentTypeError(new Module_(), args[0]);
        }
        if (!(context.receiver() instanceof Self self)) {
            throw newPrivateNoMethodError(context.receiver(), "append_features");
        }
        if (!(self.rubyObject instanceof Environment receiverEnv)) {
            throw newNoMethodError(context.receiver(), "append_features");
        }
        java.util.LinkedList<Environment> envs = new java.util.LinkedList<>();
        envs.add(receiverEnv);
        Environment env = receiverEnv.outer();
        while (env != null) {
            envs.addFirst(env);
            env = env.outer();
        }
        for (Environment e : envs) {
            for (Map.Entry<String, RubyObject> entry : e.getAll().entrySet()) {
                String k = entry.getKey();
                int firstChar = k.codePointAt(0);
                if (Character.isUpperCase(firstChar) || firstChar == '@') {
                    module.set(k, entry.getValue());
                }
            }
        }
        for (Map.Entry<String, RubyMethod> entry : self.rubyObject.class_().methods().getAll().entrySet()) {
            module.addMethod(entry.getKey(), entry.getValue());
        }
        return module;
    }

    // go: object.nilIsNil
    static RubyObject nilIsNil(CallContext context, RubyObject... args) {
        return TRUE;
    }

    // go: object.extractBlockFromArgs
    static extractBlockFromArgsResult extractBlockFromArgs(List<RubyObject> args) {
        if (args.isEmpty()) {
            return new extractBlockFromArgsResult(null, args, false);
        }
        if (!(args.get(args.size() - 1) instanceof Proc block)) {
            return new extractBlockFromArgsResult(null, args, false);
        }
        return new extractBlockFromArgsResult(block, args.subList(0, args.size() - 1), true);
    }

    // go: object.Send
    public static RubyObject send(CallContext context, String method, RubyObject... args) {
        RubyObject receiver = context.receiver();
        RubyClass class_ = receiver.class_();

        // search for the method in the ancestry tree
        while (class_ != null) {
            Optional<RubyMethod> fn = class_.methods().get(method);
            if (fn.isEmpty()) {
                class_ = class_.superClass();
                continue;
            }

            if (fn.get().visibility() == PRIVATE_METHOD && !SELF.equals(receiver.type())) {
                throw newPrivateNoMethodError(receiver, method);
            }

            return fn.get().call(context, args);
        }

        RubyObject[] methodMissingArgs = new RubyObject[args.length + 1];
        Symbol name = new Symbol();
        name.value = method;
        methodMissingArgs[0] = name;
        System.arraycopy(args, 0, methodMissingArgs, 1, args.length);

        return methodMissing(context, methodMissingArgs);
    }

    // go: object.AddMethod
    public static RubyObject addMethod(RubyObject context, String methodName, Function method) {
        RubyObject objectToExtend = context;
        Self self = context instanceof Self s ? s : null;
        boolean contextIsSelf = self != null;
        if (contextIsSelf) {
            objectToExtend = self.rubyObject;
        }
        // Go's interface assertion is structural: any RubyObject with an addMethod
        // (class, Module, eigenclass, extendedObject) satisfies extendableRubyObject.
        RubyObject extended;
        if (objectToExtend instanceof extendable) {
            extended = objectToExtend;
        } else {
            extendedObject eo = new extendedObject();
            eo.rubyObject = objectToExtend;
            eo.class_ = newEigenclass((RubyClassObject) context.class_(), new HashMap<>());
            eo.environment = newEnvironment();
            extended = eo;
        }
        ((extendable) extended).addMethod(methodName, method);
        if (contextIsSelf) {
            self.rubyObject = extended;
            return self;
        }
        return extended;
    }

    // go: object.methodMissing
    static RubyObject methodMissing(CallContext context, RubyObject... args) {
        RubyClass class_ = context.receiver().class_();

        // search for method_missing in the ancestry tree
        while (class_ != null) {
            Optional<RubyMethod> fn = class_.methods().get("method_missing");
            if (fn.isEmpty()) {
                class_ = class_.superClass();
                continue;
            }
            return fn.get().call(context, args);
        }
        throw newNoMethodError(context.receiver(), ((Symbol) args[0]).value);
    }

    // go: object.stringify
    static String stringify(RubyObject obj) {
        RubyObject stringObj;
        try {
            stringObj = send(newCallContext(null, obj), "to_s");
        } catch (RuntimeException e) {
            throw newTypeError(
                    String.format("can't convert %s into String", obj.class_().name()));
        }
        if (!(stringObj instanceof String_ str)) {
            throw newTypeError(
                    String.format(
                            "can't convert %s to String (%s#to_s gives %s)",
                            obj.class_().name(),
                            obj.class_().name(),
                            stringObj.class_().name()));
        }
        return str.value;
    }

    // go: object.stringInitialize
    static RubyObject stringInitialize(CallContext context, RubyObject... args) {
        Self self = context.receiver() instanceof Self s ? s : null;
        switch (args.length) {
            case 0:
                self.rubyObject = new String_();
                return self;
            case 1:
                if (!(args[0] instanceof String_ str)) {
                    throw newImplicitConversionTypeError(new String_(), args[0]);
                }
                String_ copy = new String_();
                copy.value = str.value;
                self.rubyObject = copy;
                return self;
            default:
                throw newWrongNumberOfArgumentsError(args.length, 1);
        }
    }

    // go: object.stringToS
    static RubyObject stringToS(CallContext context, RubyObject... args) {
        String_ str = (String_) context.receiver();
        String_ result = new String_();
        result.value = str.value;
        return result;
    }

    // go: object.stringAdd
    static RubyObject stringAdd(CallContext context, RubyObject... args) {
        String_ s = (String_) context.receiver();
        if (!(args[0] instanceof String_ add)) {
            throw newImplicitConversionTypeError(new String_(), args[0]);
        }
        String_ result = new String_();
        result.value = s.value + add.value;
        return result;
    }

    // go: object.symbolToS
    static RubyObject symbolToS(CallContext context, RubyObject... args) {
        if (context.receiver() instanceof Symbol sym) {
            String_ result = new String_();
            result.value = sym.value;
            return result;
        }
        return null;
    }
}
