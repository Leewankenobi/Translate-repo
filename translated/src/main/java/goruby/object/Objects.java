package goruby.object;

import java.util.*;

/** Package-level functions and variables of Go package object. */
public final class Objects {
    private Objects() {}

    /** Go func type `func(context CallContext, args ...RubyObject) (RubyObject, error)`. */
    @FunctionalInterface
    public interface MethodFn {
        RubyObject apply(CallContext context, RubyObject... args);
    }

    /** Go func type `func(RubyClassObject, ...RubyObject) (RubyObject, error)`. */
    @FunctionalInterface
    public interface Builder {
        RubyObject apply(RubyClassObject c, RubyObject... args);
    }

    /** Result of extractBlockFromArgs: (*Proc, []RubyObject, bool). */
    public record ExtractBlockFromArgsResult(Proc block, List<RubyObject> args, boolean ok) {}

    // go: object.classes
    static final Environment classes = classesInit();

    private static Environment classesInit() {
        return newEnvironment();
    }

    // go: object.mainObj
    static final Object_ mainObj = new Object_();

    // go: object.mainObject
    static final ExtendedObject mainObject = mainObjectInit();

    private static ExtendedObject mainObjectInit() {
        // The eigenclass field `class_` needs objectClass, which Java cannot have ready at this
        // textual position (Go orders package vars by dependency); initObject() sets it.
        ExtendedObject o = new ExtendedObject();
        o.rubyObject = mainObj;
        o.environment = newEnvironment();
        return o;
    }

    // go: object.arrayClassMethods
    static final Map<String, RubyMethod> arrayClassMethods = new LinkedHashMap<>();

    // go: object.basicObjectClassMethods
    static final Map<String, RubyMethod> basicObjectClassMethods = new LinkedHashMap<>();

    // go: object.classClassMethods
    static final Map<String, RubyMethod> classClassMethods = new LinkedHashMap<>();

    // go: object.fileClassMethods
    static final Map<String, RubyMethod> fileClassMethods = new LinkedHashMap<>();

    // go: object.hashClassMethods
    static final Map<String, RubyMethod> hashClassMethods = new LinkedHashMap<>();

    // go: object.hashMethods
    static final Map<String, RubyMethod> hashMethods = new LinkedHashMap<>();

    // go: object.fileMethods
    static final Map<String, RubyMethod> fileMethods = new LinkedHashMap<>();

    // go: object.integerClassMethods
    static final Map<String, RubyMethod> integerClassMethods = new LinkedHashMap<>();

    // go: object.nilClassMethods
    static final Map<String, RubyMethod> nilClassMethods = new LinkedHashMap<>();

    // go: object.objectClassMethods
    static final Map<String, RubyMethod> objectClassMethods = new LinkedHashMap<>();

    // go: object.objectMethods
    static final Map<String, RubyMethod> objectMethods = new LinkedHashMap<>();

    // go: object.procClassMethods
    static final Map<String, RubyMethod> procClassMethods = new LinkedHashMap<>();

    // go: object.procMethods
    static final Map<String, RubyMethod> procMethods = new LinkedHashMap<>();

    // go: object.stringClassMethods
    static final Map<String, RubyMethod> stringClassMethods = new LinkedHashMap<>();

    // go: object.symbolClassMethods
    static final Map<String, RubyMethod> symbolClassMethods = new LinkedHashMap<>();

    // go: object.comparableMethodSet
    static final Map<String, RubyMethod> comparableMethodSet = new LinkedHashMap<>();

    // go: object.arrayMethods
    static final Map<String, RubyMethod> arrayMethods = arrayMethodsInit();

    private static Map<String, RubyMethod> arrayMethodsInit() {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        m.put("push", publicMethod(Objects::arrayPush));
        m.put("unshift", publicMethod(Objects::arrayUnshift));
        return m;
    }

    // go: object.basicObjectMethods
    static final Map<String, RubyMethod> basicObjectMethods = basicObjectMethodsInit();

    private static Map<String, RubyMethod> basicObjectMethodsInit() {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        m.put("initialize", privateMethod(Objects::basicObjectInitialize));
        m.put("method_missing", privateMethod(Objects::basicObjectMethodMissing));
        return m;
    }

    // go: object.booleanTrueMethods
    static final Map<String, RubyMethod> booleanTrueMethods = booleanTrueMethodsInit();

    private static Map<String, RubyMethod> booleanTrueMethodsInit() {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        m.put("==", withArity(1, publicMethod(Objects::booleanEq)));
        m.put("!=", withArity(1, publicMethod(Objects::booleanNeq)));
        return m;
    }

    // go: object.booleanFalseMethods
    static final Map<String, RubyMethod> booleanFalseMethods = booleanFalseMethodsInit();

    private static Map<String, RubyMethod> booleanFalseMethodsInit() {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        m.put("==", withArity(1, publicMethod(Objects::booleanEq)));
        m.put("!=", withArity(1, publicMethod(Objects::booleanNeq)));
        return m;
    }

    // go: object.classInstanceMethods
    static final Map<String, RubyMethod> classInstanceMethods = classInstanceMethodsInit();

    private static Map<String, RubyMethod> classInstanceMethodsInit() {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        m.put("superclass", withArity(0, publicMethod(Objects::classSuperclass)));
        m.put("new", publicMethod(Objects::classNew));
        m.put("initialize", privateMethod(Objects::classInitialize));
        return m;
    }

    // go: object.exceptionClassMethods
    static final Map<String, RubyMethod> exceptionClassMethods = exceptionClassMethodsInit();

    private static Map<String, RubyMethod> exceptionClassMethodsInit() {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        m.put("exception", publicMethod(Objects::exceptionClassException));
        return m;
    }

    // go: object.exceptionMethods
    static final Map<String, RubyMethod> exceptionMethods = exceptionMethodsInit();

    private static Map<String, RubyMethod> exceptionMethodsInit() {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        m.put("initialize", privateMethod(Objects::exceptionInitialize));
        m.put("exception", publicMethod(Objects::exceptionException));
        m.put("to_s", withArity(0, publicMethod(Objects::exceptionToS)));
        return m;
    }

    // go: object.integerMethods
    static final Map<String, RubyMethod> integerMethods = integerMethodsInit();

    private static Map<String, RubyMethod> integerMethodsInit() {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        m.put("div", withArity(1, publicMethod(Objects::integerDiv)));
        m.put("/", withArity(1, publicMethod(Objects::integerDiv)));
        m.put("*", withArity(1, publicMethod(Objects::integerMul)));
        m.put("+", withArity(1, publicMethod(Objects::integerAdd)));
        m.put("-", withArity(1, publicMethod(Objects::integerSub)));
        m.put("%", withArity(1, publicMethod(Objects::integerModulo)));
        m.put("<", withArity(1, publicMethod(Objects::integerLt)));
        m.put(">", withArity(1, publicMethod(Objects::integerGt)));
        m.put("==", withArity(1, publicMethod(Objects::integerEq)));
        m.put("!=", withArity(1, publicMethod(Objects::integerNeq)));
        m.put(">=", withArity(1, publicMethod(Objects::integerGte)));
        m.put("<=", withArity(1, publicMethod(Objects::integerLte)));
        m.put("<=>", withArity(1, publicMethod(Objects::integerSpaceship)));
        return m;
    }

    // go: object.kernelMethodSet
    static final Map<String, RubyMethod> kernelMethodSet = kernelMethodSetInit();

    private static Map<String, RubyMethod> kernelMethodSetInit() {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        m.put("to_s", withArity(0, publicMethod(Objects::kernelToS)));
        m.put("nil?", withArity(0, publicMethod(Objects::kernelIsNil)));
        m.put("methods", publicMethod(Objects::kernelMethods));
        m.put("public_methods", publicMethod(Objects::kernelPublicMethods));
        m.put("protected_methods", publicMethod(Objects::kernelProtectedMethods));
        m.put("private_methods", publicMethod(Objects::kernelPrivateMethods));
        m.put("class", withArity(0, publicMethod(Objects::kernelClass)));
        m.put("puts", privateMethod(Objects::kernelPuts));
        m.put("require", withArity(1, privateMethod(Objects::kernelRequire)));
        m.put("extend", publicMethod(Objects::kernelExtend));
        m.put("block_given?", withArity(0, privateMethod(Objects::kernelBlockGiven)));
        m.put("tap", publicMethod(Objects::kernelTap));
        m.put("raise", privateMethod(Objects::kernelRaise));
        return m;
    }

    // go: object.moduleMethods
    static final Map<String, RubyMethod> moduleMethods = moduleMethodsInit();

    private static Map<String, RubyMethod> moduleMethodsInit() {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        m.put("ancestors", withArity(0, publicMethod(Objects::moduleAncestors)));
        m.put("included_modules", withArity(0, publicMethod(Objects::moduleIncludedModules)));
        m.put("instance_methods", publicMethod(Objects::modulePublicInstanceMethods));
        m.put("public_instance_methods", publicMethod(Objects::modulePublicInstanceMethods));
        m.put("protected_instance_methods", publicMethod(Objects::moduleProtectedInstanceMethods));
        m.put("private_instance_methods", publicMethod(Objects::modulePrivateInstanceMethods));
        m.put("include", publicMethod(Objects::moduleInclude));
        m.put("append_features", withArity(1, privateMethod(Objects::moduleAppendFeatures)));
        m.put("to_s", withArity(0, publicMethod(Objects::moduleToS)));
        m.put("inspect", withArity(0, publicMethod(Objects::moduleToS)));
        return m;
    }

    // go: object.nilMethods
    static final Map<String, RubyMethod> nilMethods = nilMethodsInit();

    private static Map<String, RubyMethod> nilMethodsInit() {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        m.put("nil?", withArity(0, publicMethod(Objects::nilIsNil)));
        return m;
    }

    // go: object.stringMethods
    static final Map<String, RubyMethod> stringMethods = stringMethodsInit();

    private static Map<String, RubyMethod> stringMethodsInit() {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        m.put("initialize", privateMethod(Objects::stringInitialize));
        m.put("to_s", withArity(0, publicMethod(Objects::stringToS)));
        m.put("+", withArity(1, publicMethod(Objects::stringAdd)));
        return m;
    }

    // go: object.symbolMethods
    static final Map<String, RubyMethod> symbolMethods = symbolMethodsInit();

    private static Map<String, RubyMethod> symbolMethodsInit() {
        Map<String, RubyMethod> m = new LinkedHashMap<>();
        m.put("to_s", withArity(0, publicMethod(Objects::symbolToS)));
        return m;
    }

    // go: object.notInstantiatable
    static final Builder notInstantiatable = (c, args) -> {
        throw newNoMethodError(c, "new");
    };

    // go: object.defaultBuilder
    static final Builder defaultBuilder = (c, args) -> {
        ClassInstance instance = new ClassInstance();
        instance.class_ = c;
        return instance;
    };

    // go: object.arrayClass
    static RubyClassObject arrayClass = arrayClassInit();

    private static RubyClassObject arrayClassInit() {
        if (arrayClass == null) {
            arrayClass = builtinClass(
                "Array",
                objectClassInit(),
                arrayMethods,
                arrayClassMethods,
                (c, args) -> newArray(args));
        }
        return arrayClass;
    }

    // go: object.basicObjectClass
    static RubyClassObject basicObjectClass = basicObjectClassInit();

    private static RubyClassObject basicObjectClassInit() {
        if (basicObjectClass == null) {
            basicObjectClass = builtinClass(
                "BasicObject",
                null,
                basicObjectMethods,
                basicObjectClassMethods,
                (c, args) -> new BasicObject());
        }
        return basicObjectClass;
    }

    // go: object.trueClass
    static RubyClassObject trueClass = trueClassInit();

    private static RubyClassObject trueClassInit() {
        if (trueClass == null) {
            trueClass = builtinClass("TrueClass", objectClassInit(), booleanTrueMethods, null, notInstantiatable);
        }
        return trueClass;
    }

    // go: object.falseClass
    static RubyClassObject falseClass = falseClassInit();

    private static RubyClassObject falseClassInit() {
        if (falseClass == null) {
            falseClass = builtinClass("FalseClass", objectClassInit(), booleanFalseMethods, null, notInstantiatable);
        }
        return falseClass;
    }

    // go: object.classClass
    // The class vars are non-final and assigned by their own initializer: Go orders package vars by
    // dependency, Java by text, so a var needed early is built (once) on demand by its initializer.
    static RubyClassObject classClass = classClassInit();

    private static RubyClassObject classClassInit() {
        if (classClass == null) {
            Class_ c = new Class_();
            c.name = "Class";
            c.superClass = moduleClassInit();
            c.instanceMethods = newMethodSet(classInstanceMethods);
            c.builder = defaultBuilder;
            classClass = c;
        }
        return classClass;
    }

    /** Go `newClass` for the package-level classes: makes sure classClass exists first. */
    private static Class_ builtinClass(
            String name,
            RubyClass superClass,
            Map<String, RubyMethod> instanceMethods,
            Map<String, RubyMethod> classMethods,
            Builder builder) {
        classClassInit();
        return newClass(name, superClass, instanceMethods, classMethods, builder);
    }

    // go: object.exceptionClass
    static RubyClassObject exceptionClass = exceptionClassInit();

    private static RubyClassObject exceptionClassInit() {
        if (exceptionClass == null) {
            exceptionClass = builtinClass(
                "Exception",
                objectClassInit(),
                exceptionMethods,
                exceptionClassMethods,
                (c, args) -> {
                    Exception_ e = new Exception_();
                    e.message = c.name();
                    return e;
                });
        }
        return exceptionClass;
    }

    // go: object.standardErrorClass
    static RubyClassObject standardErrorClass = standardErrorClassInit();

    private static RubyClassObject standardErrorClassInit() {
        if (standardErrorClass == null) {
            standardErrorClass = errorClass("StandardError", exceptionClassInit(), message -> {
                StandardError e = new StandardError();
                e.message = message;
                return e;
            });
        }
        return standardErrorClass;
    }

    /** The exception classes without methods: the builder creates an error whose message is the class name. */
    private static RubyClassObject errorClass(
            String name, RubyClass superClass, java.util.function.Function<String, RubyObject> factory) {
        return builtinClass(name, superClass, null, null, (c, args) -> factory.apply(c.name()));
    }

    // go: object.runtimeErrorClass
    static RubyClassObject runtimeErrorClass = runtimeErrorClassInit();

    private static RubyClassObject runtimeErrorClassInit() {
        if (runtimeErrorClass == null) {
            runtimeErrorClass = errorClass("RuntimeError", standardErrorClassInit(), message -> {
                RuntimeError e = new RuntimeError();
                e.message = message;
                return e;
            });
        }
        return runtimeErrorClass;
    }

    // go: object.zeroDivisionErrorClass
    static RubyClassObject zeroDivisionErrorClass = zeroDivisionErrorClassInit();

    private static RubyClassObject zeroDivisionErrorClassInit() {
        if (zeroDivisionErrorClass == null) {
            zeroDivisionErrorClass = errorClass("ZeroDivisionError", standardErrorClassInit(), message -> {
                ZeroDivisionError e = new ZeroDivisionError();
                e.message = message;
                return e;
            });
        }
        return zeroDivisionErrorClass;
    }

    // go: object.argumentErrorClass
    static RubyClassObject argumentErrorClass = argumentErrorClassInit();

    private static RubyClassObject argumentErrorClassInit() {
        if (argumentErrorClass == null) {
            argumentErrorClass = errorClass("ArgumentError", standardErrorClassInit(), message -> {
                ArgumentError e = new ArgumentError();
                e.message = message;
                return e;
            });
        }
        return argumentErrorClass;
    }

    // go: object.nameErrorClass
    static RubyClassObject nameErrorClass = nameErrorClassInit();

    private static RubyClassObject nameErrorClassInit() {
        if (nameErrorClass == null) {
            nameErrorClass = errorClass("NameError", standardErrorClassInit(), message -> {
                NameError e = new NameError();
                e.message = message;
                return e;
            });
        }
        return nameErrorClass;
    }

    // go: object.noMethodErrorClass
    static RubyClassObject noMethodErrorClass = noMethodErrorClassInit();

    private static RubyClassObject noMethodErrorClassInit() {
        if (noMethodErrorClass == null) {
            noMethodErrorClass = errorClass("NoMethodError", nameErrorClassInit(), message -> {
                NoMethodError e = new NoMethodError();
                e.message = message;
                return e;
            });
        }
        return noMethodErrorClass;
    }

    // go: object.typeErrorClass
    static RubyClassObject typeErrorClass = typeErrorClassInit();

    private static RubyClassObject typeErrorClassInit() {
        if (typeErrorClass == null) {
            typeErrorClass = errorClass("TypeError", standardErrorClassInit(), message -> {
                TypeError e = new TypeError();
                e.message = message;
                return e;
            });
        }
        return typeErrorClass;
    }

    // go: object.scriptErrorClass
    static RubyClassObject scriptErrorClass = scriptErrorClassInit();

    private static RubyClassObject scriptErrorClassInit() {
        if (scriptErrorClass == null) {
            scriptErrorClass = errorClass("ScriptError", exceptionClassInit(), message -> {
                ScriptError e = new ScriptError();
                e.message = message;
                return e;
            });
        }
        return scriptErrorClass;
    }

    // go: object.loadErrorClass
    static RubyClassObject loadErrorClass = loadErrorClassInit();

    private static RubyClassObject loadErrorClassInit() {
        if (loadErrorClass == null) {
            loadErrorClass = errorClass("LoadError", scriptErrorClassInit(), message -> {
                LoadError e = new LoadError();
                e.message = message;
                return e;
            });
        }
        return loadErrorClass;
    }

    // go: object.syntaxErrorClass
    static RubyClassObject syntaxErrorClass = syntaxErrorClassInit();

    private static RubyClassObject syntaxErrorClassInit() {
        if (syntaxErrorClass == null) {
            syntaxErrorClass = errorClass("SyntaxError", scriptErrorClassInit(), message -> {
                SyntaxError e = new SyntaxError();
                e.message = message;
                return e;
            });
        }
        return syntaxErrorClass;
    }

    // go: object.notImplementedErrorClass
    static RubyClassObject notImplementedErrorClass = notImplementedErrorClassInit();

    private static RubyClassObject notImplementedErrorClassInit() {
        if (notImplementedErrorClass == null) {
            notImplementedErrorClass = errorClass("NotImplementedError", scriptErrorClassInit(), message -> {
                NotImplementedError e = new NotImplementedError();
                e.message = message;
                return e;
            });
        }
        return notImplementedErrorClass;
    }

    // go: object.localJumpErrorClass
    static RubyClassObject localJumpErrorClass = localJumpErrorClassInit();

    private static RubyClassObject localJumpErrorClassInit() {
        if (localJumpErrorClass == null) {
            localJumpErrorClass = errorClass("LocalJumpError", standardErrorClassInit(), message -> {
                LocalJumpError e = new LocalJumpError();
                e.message = message;
                return e;
            });
        }
        return localJumpErrorClass;
    }

    // go: object.fileClass
    static RubyClassObject fileClass = fileClassInit();

    private static RubyClassObject fileClassInit() {
        if (fileClass == null) {
            fileClass = builtinClass("File", objectClassInit(), fileMethods, fileClassMethods, (c, args) -> new File());
        }
        return fileClass;
    }

    // go: object.hashClass
    static RubyClassObject hashClass = hashClassInit();

    private static RubyClassObject hashClassInit() {
        if (hashClass == null) {
            hashClass = builtinClass("Hash", objectClassInit(), hashMethods, hashClassMethods, (c, args) -> new Hash());
        }
        return hashClass;
    }

    // go: object.integerClass
    static RubyClassObject integerClass = integerClassInit();

    private static RubyClassObject integerClassInit() {
        if (integerClass == null) {
            integerClass = builtinClass("Integer", objectClassInit(), integerMethods, integerClassMethods, notInstantiatable);
        }
        return integerClass;
    }

    // go: object.moduleClass
    static RubyClassObject moduleClass = moduleClassInit();

    private static RubyClassObject moduleClassInit() {
        if (moduleClass == null) {
            Class_ c = new Class_();
            c.name = "Module";
            c.instanceMethods = newMethodSet(moduleMethods);
            c.builder = (cl, args) -> new Module_();
            moduleClass = c;
        }
        return moduleClass;
    }

    // go: object.nilClass
    static RubyClassObject nilClass = nilClassInit();

    private static RubyClassObject nilClassInit() {
        if (nilClass == null) {
            nilClass = builtinClass("NilClass", objectClassInit(), nilMethods, nilClassMethods, notInstantiatable);
        }
        return nilClass;
    }

    // go: object.procClass
    static RubyClassObject procClass = procClassInit();

    private static RubyClassObject procClassInit() {
        if (procClass == null) {
            procClass = builtinClass("Proc", objectClassInit(), procMethods, procClassMethods, (c, args) -> new Proc());
        }
        return procClass;
    }

    // go: object.stringClass
    static RubyClassObject stringClass = stringClassInit();

    private static RubyClassObject stringClassInit() {
        if (stringClass == null) {
            stringClass = builtinClass("String", objectClassInit(), stringMethods, stringClassMethods, (c, args) -> new String_());
        }
        return stringClass;
    }

    // go: object.symbolClass
    static RubyClassObject symbolClass = symbolClassInit();

    private static RubyClassObject symbolClassInit() {
        if (symbolClass == null) {
            symbolClass = builtinClass("Symbol", objectClassInit(), symbolMethods, symbolClassMethods, (c, args) -> new Symbol());
        }
        return symbolClass;
    }

    // go: object.objectClass
    static Mixin objectClass = objectClassInit();

    private static Mixin objectClassInit() {
        if (objectClass == null) {
            objectClass = newMixin(
                builtinClass(
                    "Object",
                    basicObjectClassInit(),
                    objectMethods,
                    objectClassMethods,
                    (c, args) -> new Object_()),
                kernelModuleInit());
        }
        return objectClass;
    }

    // go: object.comparableModule
    static Module_ comparableModule = comparableModuleInit();

    private static Module_ comparableModuleInit() {
        if (comparableModule == null) {
            moduleClassInit();
            comparableModule = newModule("Comparable", comparableMethodSet, null);
        }
        return comparableModule;
    }

    // go: object.kernelModule
    static Module_ kernelModule = kernelModuleInit();

    private static Module_ kernelModuleInit() {
        if (kernelModule == null) {
            moduleClassInit();
            kernelModule = newModule("Kernel", kernelMethodSet, null);
        }
        return kernelModule;
    }

    // go: object.TRUE
    public static RubyObject TRUE = boolObject(true);

    // go: object.FALSE
    public static RubyObject FALSE = boolObject(false);

    // go: object.NIL
    public static RubyObject NIL = new NilObject();

    /** Builds the Boolean singletons (Go composite literal `&Boolean{Value: v}`). */
    private static Boolean_ boolObject(boolean v) {
        Boolean_ o = new Boolean_();
        o.value = v;
        return o;
    }

    // go: object.init#object/array.go:16
    static void initArray() {
        classes.set("Array", arrayClass);
    }

    // go: object.init#object/basic_object.go:15
    static void initBasicObject() {
        classes.set("BasicObject", basicObjectClass);
    }

    // go: object.init#object/boolean.go:14
    static void initBoolean() {
        classes.set("TrueClass", trueClass);
        classes.set("FalseClass", falseClass);
    }

    // go: object.init#object/class.go:22
    static void initClass() {
        ((Class_) classClass).class_ = newEigenclass(moduleClass.class_(), classClassMethods);
        classes.set("Class", classClass);
    }

    // go: object.init#object/comparable.go:5
    static void initComparable() {
        classes.set("Comparable", comparableModule);
    }

    // go: object.init#object/exception.go:128
    static void initException() {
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
    static void initFile() {
        classes.set("File", fileClass);
    }

    // go: object.init#object/hash.go:19
    static void initHash() {
        classes.set("Hash", hashClass);
    }

    // go: object.init#object/integer.go:9
    static void initInteger() {
        classes.set("Integer", integerClass);
    }

    // go: object.init#object/kernel.go:18
    static void initKernel() {
        classes.set("Kernel", kernelModule);
    }

    // go: object.init#object/module.go:18
    static void initModule() {
        ((Class_) moduleClass).superClass = objectClass;
        classes.set("Module", moduleClass);
    }

    // go: object.init#object/nil.go:11
    static void initNil() {
        classes.set("NilClass", nilClass);
    }

    // go: object.init#object/object.go:13
    static void initObject() {
        // Second half of the mainObject literal (see mainObjectInit): its eigenclass needs objectClass.
        mainObject.class_ = newEigenclass((RubyClassObject) mainObj.class_(), new LinkedHashMap<>());
        classes.set("Object", objectClass);
    }

    // go: object.init#object/proc.go:17
    static void initProc() {
        classes.set("Proc", procClass);
    }

    // go: object.init#object/string.go:18
    static void initString() {
        classes.set("String", stringClass);
    }

    // go: object.init#object/symbol.go:15
    static void initSymbol() {
        classes.set("Symbol", symbolClass);
    }

    // go: object.NewArray
    public static Array newArray(RubyObject... elements) {
        Array arr = new Array();
        arr.elements = new ArrayList<>(Arrays.asList(elements));
        return arr;
    }

    // go: object.arrayPush
    static RubyObject arrayPush(CallContext context, RubyObject... args) {
        Array array = context.receiver() instanceof Array a ? a : null;
        array.elements.addAll(Arrays.asList(args));
        return array;
    }

    // go: object.arrayUnshift
    static RubyObject arrayUnshift(CallContext context, RubyObject... args) {
        Array array = context.receiver() instanceof Array a ? a : null;
        List<RubyObject> elements = new ArrayList<>(Arrays.asList(args));
        elements.addAll(array.elements);
        array.elements = elements;
        return array;
    }

    // go: object.basicObjectMethodMissing
    static RubyObject basicObjectMethodMissing(CallContext context, RubyObject... args) {
        if (args.length < 1) {
            throw newWrongNumberOfArgumentsError(1, 0);
        }
        if (!(args[0] instanceof Symbol method)) {
            // Go passes a typed nil *Symbol: only its type matters, so a blank Symbol stands in.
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
        CallContext_ context = new CallContext_();
        context.env = env;
        context.eval = (node, e) -> {
            throw new IllegalStateException("No eval present");
        };
        context.receiver = receiver;
        return context;
    }

    // go: object.NewClass
    public static RubyClassObject newClass(String name, RubyClass superClass, Environment env) {
        Map<String, RubyMethod> instanceMethods = new LinkedHashMap<>();
        Map<String, RubyMethod> classMethods = new LinkedHashMap<>();
        return newClassWithEnv(name, superClass, instanceMethods, classMethods, defaultBuilder, env);
    }

    // go: object.newClass
    static Class_ newClass(String name, RubyClass superClass, Map<String, RubyMethod> instanceMethods, Map<String, RubyMethod> classMethods, Builder builder) {
        return newClassWithEnv(name, superClass, instanceMethods, classMethods, builder, null);
    }

    // go: object.newClassWithEnv
    static Class_ newClassWithEnv(String name, RubyClass superClass, Map<String, RubyMethod> instanceMethods, Map<String, RubyMethod> classMethods, Builder builder, Environment env) {
        RubyClass superclassClass = classClass;
        if (superClass != null) {
            superclassClass = ((RubyClassObject) superClass).class_();
        }
        Class_ c = new Class_();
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
        if (superclass instanceof Mixin mixin) {
            return mixin.rubyClassObject;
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
        CallContext_ callContext = new CallContext_();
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
    static Eigenclass newEigenclass(RubyClass wrappedClass, Map<String, RubyMethod> methods) {
        Eigenclass e = new Eigenclass();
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
        Environment_ env = new Environment_();
        env.outer = outer;
        return env;
    }

    // go: object.NewEnvironment
    public static Environment newEnvironment() {
        return new Environment_();
    }

    // go: object.WithScopedLocalVariables
    public static Environment withScopedLocalVariables(Environment e) {
        LocalVariableGuard guard = new LocalVariableGuard();
        guard.environment = e;
        guard.localVariables = new Environment_();
        return guard;
    }

    // go: object.EnvStat
    public static Optional<EnvEntryInfo> envStat(Environment env, RubyObject obj) {
        for (Map.Entry<String, RubyObject> entry : env.getAll().entrySet()) {
            if (entry.getValue() == obj) {
                EnvEntryInfo_ info = new EnvEntryInfo_();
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

    /** The Go struct name of a Java object (Go: reflect.TypeOf(x).Elem().Name()). */
    private static String goTypeName(Object o) {
        String n = o.getClass().getSimpleName();
        return switch (n) {
            case "Class_" -> "class";
            case "Eigenclass" -> "eigenclass";
            case "Mixin" -> "mixin";
            case "Environment_" -> "environment";
            case "ExtendedObject" -> "extendedObject";
            case "ClassInstance" -> "classInstance";
            case "NilObject" -> "nilObject";
            case "BasicObject" -> "basicObject";
            case "CallContext_" -> "callContext";
            default -> n.endsWith("_") ? n.substring(0, n.length() - 1) : n;
        };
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
        if (receiver instanceof Exception__ exception) {
            exception.setErrorMessage(message);
        }
        return receiver;
    }

    // go: object.exceptionClassException
    static RubyObject exceptionClassException(CallContext context, RubyObject... args) {
        RubyObject receiver = context.receiver();
        RubyClass class_ = receiver instanceof RubyClass c ? c : null;
        if (class_ != null) {
            receiver = class_.new_();
        }
        if (class_ == null) {
            class_ = receiver.class_();
        }
        String message = class_.name();
        if (args.length == 1) {
            message = stringify(args[0]);
        }
        if (receiver instanceof Exception__ exception) {
            String msg = exception.getMessage();
            if (!msg.equals(message)) {
                exception.setErrorMessage(message);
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
        if (receiver instanceof Throwable err && err.getMessage() != null) {
            oldMessage = err.getMessage();
        }
        String message = stringify(args[0]);

        if (!oldMessage.equals(message)) {
            RubyClass class_ = receiver.class_();
            RubyObject exc = class_.new_();
            if (exc instanceof Exception__ exception) {
                exception.setErrorMessage(message);
            }
            return exc;
        }
        return receiver;
    }

    // go: object.exceptionToS
    static RubyObject exceptionToS(CallContext context, RubyObject... args) {
        if (context.receiver() instanceof Exception__ err) {
            String_ s = new String_();
            s.value = err.getMessage();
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
        SyntaxError e = new SyntaxError();
        e.message = String.format("syntax error, %s", syntaxError.getMessage());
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
                    throw newImplicitConversionTypeError(new String_(), args[0]);
                }
                try {
                    String path = java.nio.file.Path.of(str.value).toAbsolutePath().normalize().toString();
                    String_ result = new String_();
                    result.value = path;
                    return result;
                } catch (java.nio.file.InvalidPathException | java.io.IOError e) {
                    throw newNotImplementedError("Cannot determine working directory");
                }
            }
            case 2: {
                if (!(args[0] instanceof String_ filename)) {
                    throw newImplicitConversionTypeError(new String_(), args[0]);
                }
                if (!(args[1] instanceof String_ dirname)) {
                    throw newImplicitConversionTypeError(new String_(), args[0]);
                }
                // TODO (Go): make sure this is really the wanted behaviour
                try {
                    String abs = java.nio.file.Path.of(dirname.value, filename.value)
                        .toAbsolutePath().normalize().toString();
                    String_ result = new String_();
                    result.value = abs;
                    return result;
                } catch (java.nio.file.InvalidPathException | java.io.IOError e) {
                    throw newNotImplementedError("%s", e.getMessage());
                }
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
        // filepath.Dir: everything up to the last slash, cleaned; "." when empty
        String full = filename.value;
        String dir = full.substring(0, full.lastIndexOf('/') + 1);
        String dirname = dir.isEmpty() ? "." : java.nio.file.Path.of(dir).normalize().toString();
        if (dirname.isEmpty()) {
            dirname = ".";
        }
        String_ result = new String_();
        result.value = dirname;
        return result;
    }

    // go: object.hash
    static HashKey hash(RubyObject obj) {
        if (obj instanceof Hashable hashable) {
            return hashable.hashKey();
        }
        String pointer = "0x" + Integer.toHexString(System.identityHashCode(obj));
        long h = 0xcbf29ce484222325L; // FNV-1a 64 offset basis
        for (byte b : pointer.getBytes(java.nio.charset.StandardCharsets.UTF_8)) {
            h ^= (b & 0xff);
            h *= 0x100000001b3L;
        }
        return new HashKey(obj.type(), h);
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
            throw newArgumentError("comparison of Integer with %s failed", ((RubyObject) args[0].class_()).inspect());
        }
        return i.value < right.value ? TRUE : FALSE;
    }

    // go: object.integerGt
    static RubyObject integerGt(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ right)) {
            throw newArgumentError("comparison of Integer with %s failed", ((RubyObject) args[0].class_()).inspect());
        }
        return i.value > right.value ? TRUE : FALSE;
    }

    // go: object.integerEq
    static RubyObject integerEq(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ right)) {
            throw newArgumentError("comparison of Integer with %s failed", ((RubyObject) args[0].class_()).inspect());
        }
        return i.value == right.value ? TRUE : FALSE;
    }

    // go: object.integerNeq
    static RubyObject integerNeq(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ right)) {
            throw newArgumentError("comparison of Integer with %s failed", ((RubyObject) args[0].class_()).inspect());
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
            throw newArgumentError("comparison of Integer with %s failed", ((RubyObject) args[0].class_()).inspect());
        }
        return i.value >= right.value ? TRUE : FALSE;
    }

    // go: object.integerLte
    static RubyObject integerLte(CallContext context, RubyObject... args) {
        Integer_ i = (Integer_) context.receiver();
        if (!(args[0] instanceof Integer_ right)) {
            throw newArgumentError("comparison of Integer with %s failed", ((RubyObject) args[0].class_()).inspect());
        }
        return i.value <= right.value ? TRUE : FALSE;
    }

    // go: object.getMethods
    static Array getMethods(RubyClass class_, MethodVisibility visibility, boolean addSuperMethods) {
        List<RubyObject> methodSymbols = new ArrayList<>();
        while (class_ != null) {
            Map<String, RubyMethod> methods = class_.methods().getAll();
            for (Map.Entry<String, RubyMethod> entry : methods.entrySet()) {
                if (entry.getValue().visibility() == visibility) {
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
        String val = String.format("#<%s:%s>", receiver.class_().name(),
            "0x" + Integer.toHexString(System.identityHashCode(receiver)));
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

        ExtendedObject extended = receiver instanceof ExtendedObject e ? e : null;

        if (!showInstanceMethods && extended == null) {
            return new Array();
        }

        if (!showInstanceMethods) {
            class_ = extended.class_;
        }

        Array publicMethods = getMethods(class_, MethodVisibility.PUBLIC_METHOD, showInstanceMethods);
        Array protectedMethods = getMethods(class_, MethodVisibility.PROTECTED_METHOD, showInstanceMethods);
        List<RubyObject> elements = new ArrayList<>(publicMethods.elements);
        elements.addAll(protectedMethods.elements);
        Array result = new Array();
        result.elements = elements;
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
        return getMethods(class_, MethodVisibility.PUBLIC_METHOD, showSuperClassMethods);
    }

    // go: object.kernelProtectedMethods
    static RubyObject kernelProtectedMethods(CallContext context, RubyObject... args) {
        boolean showSuperClassMethods = true;
        if (args.length == 1) {
            Boolean_ boolean_ = args[0] instanceof Boolean_ b ? b : (Boolean_) TRUE;
            showSuperClassMethods = boolean_.value;
        }
        RubyClass class_ = context.receiver().class_();
        return getMethods(class_, MethodVisibility.PROTECTED_METHOD, showSuperClassMethods);
    }

    // go: object.kernelPrivateMethods
    static RubyObject kernelPrivateMethods(CallContext context, RubyObject... args) {
        boolean showSuperClassMethods = true;
        if (args.length == 1) {
            Boolean_ boolean_ = args[0] instanceof Boolean_ b ? b : (Boolean_) TRUE;
            showSuperClassMethods = boolean_.value;
        }
        RubyClass class_ = context.receiver().class_();
        return getMethods(class_, MethodVisibility.PRIVATE_METHOD, showSuperClassMethods);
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
        String absolutePath;
        try {
            absolutePath = java.nio.file.Path.of(filename).toAbsolutePath().normalize().toString();
        } catch (java.nio.file.InvalidPathException | java.io.IOError e) {
            absolutePath = "";
        }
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

        byte[] file = new byte[0];
        boolean notExist = false;
        try {
            file = java.nio.file.Files.readAllBytes(java.nio.file.Path.of(filename));
        } catch (java.nio.file.NoSuchFileException e) {
            notExist = true;
        } catch (java.io.IOException e) {
            // like Go: the read error is ignored, the (empty) content is parsed
        }
        if (notExist) {
            boolean found = false;
            Array loadPath = (Array) context.env().get("$:").orElse(null);
            for (RubyObject p : loadPath.elements) {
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

        goruby.ast.Program prog;
        try {
            prog = goruby.parser.Parsers.parseFile(new goruby.gotoken.FileSet(), absolutePath, file,
                new goruby.parser.Mode(0));
        } catch (goruby.parser.Errors | java.io.IOException e) {
            throw newSyntaxError(e);
        }
        try {
            context.eval(prog, withScopedLocalVariables(context.env()));
        } catch (RuntimeException e) {
            throw new IllegalStateException("require: " + e.getMessage(), e);
        }
        String_ loadedPath = new String_();
        loadedPath.value = absolutePath;
        arr.elements.add(loadedPath);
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
        ExtendedObject extended = new ExtendedObject();
        extended.rubyObject = context.receiver();
        extended.class_ = newEigenclass(
            newMixin((RubyClassObject) context.receiver().class_(), modules),
            new LinkedHashMap<>());
        EnvEntryInfo info = envStat(context.env(), context.receiver()).orElse(null);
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
        ExtractBlockFromArgsResult extracted = extractBlockFromArgs(Arrays.asList(args));
        if (!extracted.ok()) {
            throw newNoBlockGivenLocalJumpError();
        }
        if (extracted.args().size() != 0) {
            throw newWrongNumberOfArgumentsError(0, 1);
        }
        extracted.block().call(context, context.receiver());
        return context.receiver();
    }

    // go: object.kernelRaise
    static RubyObject kernelRaise(CallContext context, RubyObject... args) {
        if (args.length == 1) {
            if (args[0] instanceof String_ arg) {
                throw newRuntimeError("%s", arg.value);
            }
            RubyObject exc;
            try {
                exc = send(newCallContext(context.env(), args[0]), "exception");
            } catch (RuntimeException e) {
                throw newTypeError("exception class/object expected");
            }
            if (exc instanceof Throwable excAsErr) {
                if (excAsErr instanceof RuntimeException re) {
                    throw re;
                }
                throw new IllegalStateException(excAsErr.getMessage(), excAsErr);
            }
            return null;
        }
        throw newRuntimeError("%s", "");
    }

    // go: object.withArity
    static RubyMethod withArity(int arity, RubyMethod fn) {
        Method m = new Method();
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
    static RubyMethod publicMethod(MethodFn fn) {
        Method m = new Method();
        m.visibility = MethodVisibility.PUBLIC_METHOD;
        m.fn = fn;
        return m;
    }

    // go: object.protectedMethod
    static RubyMethod protectedMethod(MethodFn fn) {
        Method m = new Method();
        m.visibility = MethodVisibility.PROTECTED_METHOD;
        m.fn = fn;
        return m;
    }

    // go: object.privateMethod
    static RubyMethod privateMethod(MethodFn fn) {
        Method m = new Method();
        m.visibility = MethodVisibility.PRIVATE_METHOD;
        m.fn = fn;
        return m;
    }

    // go: object.NewMethodSet
    public static SettableMethodSet newMethodSet(Map<String, RubyMethod> methods) {
        MethodSet_ set = new MethodSet_();
        set.methods = methods;
        return set;
    }

    // go: object.newMixin
    static Mixin newMixin(RubyClassObject class_, Module_... modules) {
        Mixin m = new Mixin();
        m.rubyClassObject = class_;
        m.modules = new ArrayList<>(Arrays.asList(modules));
        return m;
    }

    // go: object.NewModule
    public static Module_ newModule(String name, Environment outerEnv) {
        Map<String, RubyMethod> methods = new LinkedHashMap<>();
        return newModule(name, methods, outerEnv);
    }

    // go: object.newModule
    static Module_ newModule(String name, Map<String, RubyMethod> methods, Environment outerEnv) {
        if (methods == null) {
            methods = new LinkedHashMap<>();
        }
        Module_ m = new Module_();
        m.name = name;
        m.class_ = newEigenclass(moduleClass, methods);
        m.environment = newEnclosedEnvironment(outerEnv);
        return m;
    }

    // go: object.moduleToS
    static RubyObject moduleToS(CallContext context, RubyObject... args) {
        RubyObject receiver = context.receiver();
        if (receiver instanceof Self self) {
            receiver = self.rubyObject;
        }
        if (receiver instanceof RubyClass class_ && !class_.name().isEmpty()) {
            return newStringObject(class_.name());
        }
        String val = "#<" + receiver.class_().name() + ":0x"
            + Integer.toHexString(System.identityHashCode(receiver)) + ">";
        return newStringObject(val);
    }

    /** Builds a Ruby String (Go composite literal `&String{Value: v}`). */
    private static String_ newStringObject(String value) {
        String_ s = new String_();
        s.value = value;
        return s;
    }

    // go: object.moduleAncestors
    static RubyObject moduleAncestors(CallContext context, RubyObject... args) {
        RubyClassObject class_ = (RubyClassObject) context.receiver();
        List<RubyObject> ancestors = new ArrayList<>();
        ancestors.add(newStringObject(class_.inspect()));

        if (class_ instanceof Mixin mixin) {
            for (Module_ m : mixin.modules) {
                ancestors.add(newStringObject(m.name));
            }
        }
        RubyClass superClass = class_.superClass();
        if (superClass != null) {
            CallContext callContext = newCallContext(context.env(), (RubyObject) superClass);
            RubyObject superAncestors = moduleAncestors(callContext);
            ancestors.addAll(((Array) superAncestors).elements);
        }
        Array result = new Array();
        result.elements = ancestors;
        return result;
    }

    // go: object.moduleIncludedModules
    static RubyObject moduleIncludedModules(CallContext context, RubyObject... args) {
        RubyClassObject class_ = (RubyClassObject) context.receiver();
        List<RubyObject> includedModules = new ArrayList<>();

        if (class_ instanceof Mixin mixin) {
            for (Module_ m : mixin.modules) {
                includedModules.add(newStringObject(m.name));
            }
        }

        RubyClass superClass = class_.superClass();
        if (superClass != null) {
            CallContext callContext = newCallContext(context.env(), (RubyObject) superClass);
            RubyObject superIncludedModules = moduleIncludedModules(callContext);
            includedModules.addAll(((Array) superIncludedModules).elements);
        }

        Array result = new Array();
        result.elements = includedModules;
        return result;
    }

    // go: object.modulePublicInstanceMethods
    static RubyObject modulePublicInstanceMethods(CallContext context, RubyObject... args) {
        return instanceMethodsOfVisibility(context, MethodVisibility.PUBLIC_METHOD, args);
    }

    /** Shared body of the public/protected/private_instance_methods implementations. */
    private static RubyObject instanceMethodsOfVisibility(
            CallContext context, MethodVisibility visibility, RubyObject[] args) {
        boolean showSuperClassInstanceMethods = true;
        if (args.length == 1) {
            Boolean_ boolean_ = args[0] instanceof Boolean_ b ? b : (Boolean_) TRUE;
            showSuperClassInstanceMethods = boolean_.value;
        }
        RubyClass class_ = (RubyClass) context.receiver();

        return getMethods(class_, visibility, showSuperClassInstanceMethods);
    }

    // go: object.moduleProtectedInstanceMethods
    static RubyObject moduleProtectedInstanceMethods(CallContext context, RubyObject... args) {
        return instanceMethodsOfVisibility(context, MethodVisibility.PROTECTED_METHOD, args);
    }

    // go: object.modulePrivateInstanceMethods
    static RubyObject modulePrivateInstanceMethods(CallContext context, RubyObject... args) {
        return instanceMethodsOfVisibility(context, MethodVisibility.PRIVATE_METHOD, args);
    }

    // go: object.moduleInclude
    static RubyObject moduleInclude(CallContext context, RubyObject... args) {
        if (args.length == 0) {
            throw newWrongNumberOfArgumentsError(1, 0);
        }
        LinkedList<RubyObject> modules = new LinkedList<>();
        for (RubyObject a : args) {
            if (!(a instanceof Module_ mod)) {
                throw newWrongArgumentTypeError(new Module_(), a);
            }
            modules.addFirst(mod);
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
        LinkedList<Environment> envs = new LinkedList<>();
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
    static ExtractBlockFromArgsResult extractBlockFromArgs(List<RubyObject> args) {
        if (args.isEmpty()) {
            return new ExtractBlockFromArgsResult(null, args, false);
        }
        if (!(args.get(args.size() - 1) instanceof Proc block)) {
            return new ExtractBlockFromArgsResult(null, args, false);
        }
        return new ExtractBlockFromArgsResult(block, args.subList(0, args.size() - 1), true);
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

            if (fn.get().visibility() == MethodVisibility.PRIVATE_METHOD && receiver.type() != Type.SELF) {
                throw newPrivateNoMethodError(receiver, method);
            }

            return fn.get().call(context, args);
        }

        Symbol methodSymbol = new Symbol();
        methodSymbol.value = method;
        RubyObject[] methodMissingArgs = new RubyObject[args.length + 1];
        methodMissingArgs[0] = methodSymbol;
        System.arraycopy(args, 0, methodMissingArgs, 1, args.length);

        return methodMissing(context, methodMissingArgs);
    }

    // go: object.AddMethod
    public static RubyObject addMethod(RubyObject context, String methodName, Function method) {
        RubyObject objectToExtend = context;
        Self self = context instanceof Self s ? s : null;
        if (self != null) {
            objectToExtend = self.rubyObject;
        }
        RubyObject extended;
        if (objectToExtend instanceof Extendable) {
            extended = objectToExtend;
        } else {
            ExtendedObject eo = new ExtendedObject();
            eo.rubyObject = objectToExtend;
            eo.class_ = newEigenclass((RubyClassObject) context.class_(), new LinkedHashMap<>());
            eo.environment = newEnvironment();
            extended = eo;
        }
        ((Extendable) extended).addMethod(methodName, method);
        if (self != null) {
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
            throw newTypeError(String.format("can't convert %s into String", obj.class_().name()));
        }
        if (!(stringObj instanceof String_ str)) {
            throw newTypeError(String.format(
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
                self.rubyObject = newStringObject(str.value);
                return self;
            default:
                throw newWrongNumberOfArgumentsError(args.length, 1);
        }
    }

    // go: object.stringToS
    static RubyObject stringToS(CallContext context, RubyObject... args) {
        String_ str = (String_) context.receiver();
        return newStringObject(str.value);
    }

    // go: object.stringAdd
    static RubyObject stringAdd(CallContext context, RubyObject... args) {
        String_ s = (String_) context.receiver();
        if (!(args[0] instanceof String_ add)) {
            throw newImplicitConversionTypeError(new String_(), args[0]);
        }
        return newStringObject(s.value + add.value);
    }

    // go: object.symbolToS
    static RubyObject symbolToS(CallContext context, RubyObject... args) {
        if (context.receiver() instanceof Symbol sym) {
            return newStringObject(sym.value);
        }
        return null;
    }

    // Go runs init() functions at package load, in file-name order; Java runs them when this class is first used.
    static {
        initArray();
        initBasicObject();
        initBoolean();
        initClass();
        initComparable();
        initException();
        initFile();
        initHash();
        initInteger();
        initKernel();
        initModule();
        initNil();
        initObject();
        initProc();
        initString();
        initSymbol();
    }
}
