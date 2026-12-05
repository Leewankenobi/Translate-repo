package object;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

// go: object.environment
final class environment_ implements Environment {
    Map<String, RubyObject> store;
    Environment outer;

    // go: object.environment.Get
    public Optional<RubyObject> get(String name) {
        // A stored nil cannot be told from an absent key (accepted, see CONVENTIONS.md).
        RubyObject obj = store.get(name);
        if (obj == null && outer != null) {
            return outer.get(name);
        }
        return Optional.ofNullable(obj);
    }

    // go: object.environment.GetAll
    public Map<String, RubyObject> getAll() {
        return clone_().store;
    }

    // go: object.environment.Set
    public RubyObject set(String name, RubyObject val) {
        store.put(name, val);
        return val;
    }

    // go: object.environment.SetGlobal
    public RubyObject setGlobal(String name, RubyObject val) {
        Environment env = this;
        while (env.outer() != null) {
            env = env.outer();
        }
        env.set(name, val);
        return val;
    }

    // go: object.environment.Unset
    public RubyObject unset(String key) {
        // Go returns nil for a missing key; Map.remove does the same.
        return store.remove(key);
    }

    // go: object.environment.Outer
    public Environment outer() {
        return outer;
    }

    // go: object.environment.Enclose
    public Environment enclose(Environment outer) {
        environment_ env = clone_();
        env.outer = outer;
        return env;
    }

    // go: object.environment.Clone
    public Environment clone() {
        return clone_();
    }

    // go: object.environment.clone
    environment_ clone_() {
        environment_ env = new environment_();
        env.store = new HashMap<>(store);
        env.outer = null;
        return env;
    }

    // go: object.environment.String
    public String string() {
        // Mirrors fmt's %v on a map: "map[k1:v1 k2:v2]" with keys in sorted order.
        StringBuilder out = new StringBuilder("map[");
        boolean first = true;
        for (Map.Entry<String, RubyObject> entry : new TreeMap<>(store).entrySet()) {
            if (!first) {
                out.append(' ');
            }
            first = false;
            RubyObject val = entry.getValue();
            out.append(entry.getKey()).append(':').append(val == null ? "<nil>" : val.toString());
        }
        return out.append(']').toString();
    }

    /** Go prints values through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
