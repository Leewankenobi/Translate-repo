package goruby.object;

import java.util.*;

// go: object.localVariableGuard
final class LocalVariableGuard implements Environment {
    /** Embedded Environment. */
    Environment environment;
    Environment_ localVariables;

    // go: object.localVariableGuard.isLocalVariable
    boolean isLocalVariable(String name) {
        // Go note: TODO encapsulate this logic somewhere where the choice is first done, e.g. parser
        int firstChar = name.codePointAt(0);
        return Character.isLowerCase(firstChar) && firstChar != '@' && !name.equals("self");
    }

    // go: object.localVariableGuard.Set
    @Override
    public RubyObject set(String name, RubyObject value) {
        if (isLocalVariable(name)) {
            return localVariables.set(name, value);
        }
        return environment.set(name, value);
    }

    // go: object.localVariableGuard.Get
    @Override
    public Optional<RubyObject> get(String name) {
        if (isLocalVariable(name)) {
            return localVariables.get(name);
        }
        return environment.get(name);
    }

    // go: object.localVariableGuard.GetAll
    @Override
    public Map<String, RubyObject> getAll() {
        Map<String, RubyObject> store = environment.clone().getAll();
        store.putAll(localVariables.clone_().store);
        return store;
    }

    // go: object.localVariableGuard.Unset
    @Override
    public RubyObject unset(String key) {
        if (isLocalVariable(key)) {
            return localVariables.unset(key);
        }
        return environment.unset(key);
    }

    // go: object.localVariableGuard.Clone
    @Override
    public Environment clone() {
        // Go: a struct literal; fields are set after creation (no constructor args).
        LocalVariableGuard guard = new LocalVariableGuard();
        guard.environment = environment.clone();
        guard.localVariables = localVariables.clone_();
        return guard;
    }

    // Promoted methods of the embedded Environment (no Go id; plain delegation).
    @Override
    public RubyObject setGlobal(String name, RubyObject val) { return environment.setGlobal(name, val); }
    @Override
    public Environment outer() { return environment.outer(); }
}
