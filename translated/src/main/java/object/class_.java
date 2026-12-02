package object;

import java.util.Map;
import java.util.Optional;

/** class represents a Ruby Class object. */
// go: object.class
final class class_ implements RubyClassObject, extendable, hashable, Environment {
    String name = "";
    RubyClass superClass;
    RubyClass class_;
    SettableMethodSet instanceMethods;
    BuilderFunc builder;
    public Environment environment; // embedded Environment

    // go: object.class.Inspect
    public String inspect() {
        throw new Error("TODO: object.class.Inspect");
    }

    // go: object.class.Type
    public String type() {
        throw new Error("TODO: object.class.Type");
    }

    // go: object.class.Class
    public RubyClass class_() {
        throw new Error("TODO: object.class.Class");
    }

    // go: object.class.SuperClass
    public RubyClass superClass() {
        throw new Error("TODO: object.class.SuperClass");
    }

    // go: object.class.Methods
    public MethodSet methods() {
        throw new Error("TODO: object.class.Methods");
    }

    // go: object.class.hashKey
    public hashKey hashKey() {
        throw new Error("TODO: object.class.hashKey");
    }

    // go: object.class.addMethod
    public void addMethod(String name, RubyMethod method) {
        throw new Error("TODO: object.class.addMethod");
    }

    // go: object.class.New
    public RubyObject new_(RubyObject... args) {
        throw new Error("TODO: object.class.New");
    }

    // go: object.class.Name
    public String name() {
        throw new Error("TODO: object.class.Name");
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
