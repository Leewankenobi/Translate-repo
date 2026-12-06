package goruby.object;

import java.util.*;

// go: object.eigenclass
final class Eigenclass implements RubyClassObject, Extendable, Environment {
    SettableMethodSet methods;
    RubyClass wrappedClass;
    /** Embedded Environment. */
    Environment environment;

    // go: object.eigenclass.Inspect
    @Override
    public String inspect() {
        if (wrappedClass != null) {
            return ((RubyClassObject) wrappedClass).inspect();
        }
        return "(singleton class)";
    }

    // go: object.eigenclass.Type
    @Override
    public Type type() {
        return Type.EIGENCLASS_OBJ;
    }

    // go: object.eigenclass.Class
    @Override
    public RubyClass class_() {
        if (wrappedClass != null) {
            return wrappedClass;
        }
        return Objects.classClass;
    }

    // go: object.eigenclass.Methods
    @Override
    public MethodSet methods() {
        return methods;
    }

    // go: object.eigenclass.SuperClass
    @Override
    public RubyClass superClass() {
        if (wrappedClass != null) {
            return wrappedClass;
        }
        return Objects.objectClass;
    }

    // go: object.eigenclass.New
    @Override
    public RubyObject new_(RubyObject... args) {
        return wrappedClass.new_(args);
    }

    // go: object.eigenclass.Name
    @Override
    public String name() {
        return wrappedClass.name();
    }

    // go: object.eigenclass.addMethod
    @Override
    public void addMethod(String name, RubyMethod method) {
        methods.set(name, method);
    }

    // Promoted methods of the embedded Environment (no Go id; plain delegation).
    @Override
    public Optional<RubyObject> get(String key) { return environment.get(key); }
    @Override
    public Map<String, RubyObject> getAll() { return environment.getAll(); }
    @Override
    public RubyObject set(String key, RubyObject object) { return environment.set(key, object); }
    @Override
    public RubyObject unset(String key) { return environment.unset(key); }
    @Override
    public RubyObject setGlobal(String name, RubyObject val) { return environment.setGlobal(name, val); }
    @Override
    public Environment outer() { return environment.outer(); }
    @Override
    public Environment clone() { return environment.clone(); }
}
