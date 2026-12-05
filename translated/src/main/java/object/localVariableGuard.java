package object;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

// go: object.localVariableGuard
final class localVariableGuard implements Environment {
    public Environment environment; // embedded Environment
    environment_ localVariables;

    // go: object.localVariableGuard.isLocalVariable
    boolean isLocalVariable(String name) {
        // Like Go, an empty name panics (index out of range) on the first character.
        int firstChar = name.codePointAt(0);
        // Note (from the Go source): encapsulate this logic somewhere where the choice is first done, e.g. parser
        return Character.isLowerCase(firstChar) && firstChar != '@' && !name.equals("self");
    }

    // go: object.localVariableGuard.Set
    public RubyObject set(String name, RubyObject value) {
        if (isLocalVariable(name)) {
            return localVariables.set(name, value);
        }
        return environment.set(name, value);
    }

    // go: object.localVariableGuard.Get
    public Optional<RubyObject> get(String name) {
        if (isLocalVariable(name)) {
            return localVariables.get(name);
        }
        return environment.get(name);
    }

    // go: object.localVariableGuard.GetAll
    public Map<String, RubyObject> getAll() {
        // Copy, so the result is always a fresh mutable map as in Go.
        Map<String, RubyObject> store = new HashMap<>(environment.clone().getAll());
        store.putAll(localVariables.clone_().store);
        return store;
    }

    // go: object.localVariableGuard.Unset
    public RubyObject unset(String key) {
        if (isLocalVariable(key)) {
            return localVariables.unset(key);
        }
        return environment.unset(key);
    }

    // go: object.localVariableGuard.Clone
    public Environment clone() {
        localVariableGuard guard = new localVariableGuard();
        guard.environment = environment.clone();
        guard.localVariables = localVariables.clone_();
        return guard;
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
