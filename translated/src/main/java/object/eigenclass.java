package object;

import java.util.Map;
import java.util.Optional;

// go: object.eigenclass
final class eigenclass implements RubyClassObject, extendable, Environment {
    SettableMethodSet methods;
    RubyClass wrappedClass;
    public Environment environment; // embedded Environment

    // go: object.eigenclass.Inspect
    public String inspect() {
        if (this.wrappedClass != null) {
            return ((RubyClassObject) this.wrappedClass).inspect();
        }
        return "(singleton class)";
    }

    // go: object.eigenclass.Type
    public String type() {
        return ObjectPackage.EIGENCLASS_OBJ;
    }

    // go: object.eigenclass.Class
    public RubyClass class_() {
        if (this.wrappedClass != null) {
            return this.wrappedClass;
        }
        return ObjectPackage.classClass;
    }

    // go: object.eigenclass.Methods
    public MethodSet methods() {
        return this.methods;
    }

    // go: object.eigenclass.SuperClass
    public RubyClass superClass() {
        if (this.wrappedClass != null) {
            return this.wrappedClass;
        }
        return ObjectPackage.objectClass;
    }

    // go: object.eigenclass.New
    public RubyObject new_(RubyObject... args) {
        return this.wrappedClass.new_(args);
    }

    // go: object.eigenclass.Name
    public String name() {
        return this.wrappedClass.name();
    }

    // go: object.eigenclass.addMethod
    public void addMethod(String name, RubyMethod method) {
        this.methods.set(name, method);
    }

    // Promoted methods of the embedded Environment (no Go declaration of their own).
    @Override
    public Optional<RubyObject> get(String key) {
        return environment.get(key);
    }

    @Override
    public Map<String, RubyObject> getAll() {
        return environment.getAll();
    }

    @Override
    public RubyObject set(String key, RubyObject object) {
        return environment.set(key, object);
    }

    @Override
    public RubyObject unset(String key) {
        return environment.unset(key);
    }

    @Override
    public RubyObject setGlobal(String name, RubyObject val) {
        return environment.setGlobal(name, val);
    }

    @Override
    public Environment outer() {
        return environment.outer();
    }

    @Override
    public Environment clone() {
        return environment.clone();
    }
}
