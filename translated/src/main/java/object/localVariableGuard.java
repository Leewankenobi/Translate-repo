package object;

import java.util.Map;
import java.util.Optional;

// go: object.localVariableGuard
final class localVariableGuard implements Environment {
    public Environment environment; // embedded Environment
    environment_ localVariables;

    // go: object.localVariableGuard.isLocalVariable
    boolean isLocalVariable(String name) {
        throw new Error("TODO: object.localVariableGuard.isLocalVariable");
    }

    // go: object.localVariableGuard.Set
    public RubyObject set(String name, RubyObject value) {
        throw new Error("TODO: object.localVariableGuard.Set");
    }

    // go: object.localVariableGuard.Get
    public Optional<RubyObject> get(String name) {
        throw new Error("TODO: object.localVariableGuard.Get");
    }

    // go: object.localVariableGuard.GetAll
    public Map<String, RubyObject> getAll() {
        throw new Error("TODO: object.localVariableGuard.GetAll");
    }

    // go: object.localVariableGuard.Unset
    public RubyObject unset(String key) {
        throw new Error("TODO: object.localVariableGuard.Unset");
    }

    // go: object.localVariableGuard.Clone
    public Environment clone() {
        throw new Error("TODO: object.localVariableGuard.Clone");
    }

    // Promoted methods of the embedded Environment (no Go declaration of their own).
    @Override
    public RubyObject setGlobal(String name, RubyObject val) {
        return environment.setGlobal(name, val);
    }

    @Override
    public Environment outer() {
        return environment.outer();
    }
}
