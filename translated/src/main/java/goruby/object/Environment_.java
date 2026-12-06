package goruby.object;

import java.util.*;

// go: object.environment
final class Environment_ implements Environment {
    Map<String, RubyObject> store = new LinkedHashMap<>();
    Environment outer;

    // go: object.environment.Get
    @Override
    public Optional<RubyObject> get(String name) {
        if (store.containsKey(name)) {
            return Optional.ofNullable(store.get(name));
        }
        if (outer != null) {
            return outer.get(name);
        }
        return Optional.empty();
    }

    // go: object.environment.GetAll
    @Override
    public Map<String, RubyObject> getAll() {
        return clone_().store;
    }

    // go: object.environment.Set
    @Override
    public RubyObject set(String name, RubyObject val) {
        store.put(name, val);
        return val;
    }

    // go: object.environment.SetGlobal
    @Override
    public RubyObject setGlobal(String name, RubyObject val) {
        Environment env = this;
        while (env.outer() != null) {
            env = env.outer();
        }
        env.set(name, val);
        return val;
    }

    // go: object.environment.Unset
    @Override
    public RubyObject unset(String key) {
        return store.remove(key);
    }

    // go: object.environment.Outer
    @Override
    public Environment outer() {
        return outer;
    }

    // go: object.environment.Enclose
    public Environment enclose(Environment outer) {
        Environment_ env = clone_();
        env.outer = outer;
        return env;
    }

    // go: object.environment.Clone
    @Override
    public Environment clone() {
        return clone_();
    }

    // go: object.environment.clone
    Environment_ clone_() {
        Environment_ env = new Environment_();
        env.store.putAll(store);
        return env;
    }

    // go: object.environment.String
    @Override
    public String toString() {
        // Go: fmt.Fprintf("%v", map) -> "map[k1:v1 k2:v2]" with keys in sorted order
        List<String> keys = new ArrayList<>(store.keySet());
        Collections.sort(keys);
        StringJoiner sj = new StringJoiner(" ", "map[", "]");
        for (String k : keys) {
            RubyObject v = store.get(k);
            sj.add(k + ":" + (v == null ? "<nil>" : v.toString()));
        }
        return sj.toString();
    }
}
