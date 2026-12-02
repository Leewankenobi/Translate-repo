package object;

import java.util.Map;
import java.util.Optional;

// go: object.environment
final class environment_ implements Environment {
    Map<String, RubyObject> store;
    Environment outer;

    // go: object.environment.Get
    public Optional<RubyObject> get(String name) {
        throw new Error("TODO: object.environment.Get");
    }

    // go: object.environment.GetAll
    public Map<String, RubyObject> getAll() {
        throw new Error("TODO: object.environment.GetAll");
    }

    // go: object.environment.Set
    public RubyObject set(String name, RubyObject val) {
        throw new Error("TODO: object.environment.Set");
    }

    // go: object.environment.SetGlobal
    public RubyObject setGlobal(String name, RubyObject val) {
        throw new Error("TODO: object.environment.SetGlobal");
    }

    // go: object.environment.Unset
    public RubyObject unset(String key) {
        throw new Error("TODO: object.environment.Unset");
    }

    // go: object.environment.Outer
    public Environment outer() {
        throw new Error("TODO: object.environment.Outer");
    }

    // go: object.environment.Enclose
    public Environment enclose(Environment outer) {
        throw new Error("TODO: object.environment.Enclose");
    }

    // go: object.environment.Clone
    public Environment clone() {
        throw new Error("TODO: object.environment.Clone");
    }

    // go: object.environment.clone
    environment_ clone_() {
        throw new Error("TODO: object.environment.clone");
    }

    // go: object.environment.String
    public String string() {
        throw new Error("TODO: object.environment.String");
    }

    /** Go prints values through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
