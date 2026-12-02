package object;

import java.util.Map;
import java.util.Optional;

// go: object.Module
public final class Module_ implements RubyObject, extendable, hashable, Environment {
    String name = "";
    eigenclass class_;
    public Environment environment; // embedded Environment

    // go: object.Module.Inspect
    public String inspect() {
        throw new Error("TODO: object.Module.Inspect");
    }

    // go: object.Module.Type
    public String type() {
        throw new Error("TODO: object.Module.Type");
    }

    // go: object.Module.Class
    public RubyClass class_() {
        throw new Error("TODO: object.Module.Class");
    }

    // go: object.Module.hashKey
    public hashKey hashKey() {
        throw new Error("TODO: object.Module.hashKey");
    }

    // go: object.Module.addMethod
    public void addMethod(String name, RubyMethod method) {
        throw new Error("TODO: object.Module.addMethod");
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
