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
        throw new Error("TODO: object.eigenclass.Inspect");
    }

    // go: object.eigenclass.Type
    public String type() {
        throw new Error("TODO: object.eigenclass.Type");
    }

    // go: object.eigenclass.Class
    public RubyClass class_() {
        throw new Error("TODO: object.eigenclass.Class");
    }

    // go: object.eigenclass.Methods
    public MethodSet methods() {
        throw new Error("TODO: object.eigenclass.Methods");
    }

    // go: object.eigenclass.SuperClass
    public RubyClass superClass() {
        throw new Error("TODO: object.eigenclass.SuperClass");
    }

    // go: object.eigenclass.New
    public RubyObject new_(RubyObject... args) {
        throw new Error("TODO: object.eigenclass.New");
    }

    // go: object.eigenclass.Name
    public String name() {
        throw new Error("TODO: object.eigenclass.Name");
    }

    // go: object.eigenclass.addMethod
    public void addMethod(String name, RubyMethod method) {
        throw new Error("TODO: object.eigenclass.addMethod");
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
