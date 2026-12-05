package object;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

// go: object.methodSet
final class methodSet_ implements SettableMethodSet {
    Map<String, RubyMethod> methods;

    // go: object.methodSet.GetAll
    public Map<String, RubyMethod> getAll() {
        Map<String, RubyMethod> result = new HashMap<>();
        if (methods != null) {
            result.putAll(methods);
        }
        return result;
    }

    // go: object.methodSet.Get
    public Optional<RubyMethod> get(String name) {
        if (methods == null) {
            return Optional.empty();
        }
        // Go: method, ok := m.methods[name] -- ok is true for a present key even if
        // its value is nil. Optional cannot hold null, so a present nil entry is
        // reported as a present placeholder method that fails if it is ever called
        // (calling a nil RubyMethod panics in Go).
        RubyMethod method = methods.get(name);
        if (method == null) {
            if (!methods.containsKey(name)) {
                return Optional.empty();
            }
            method = new RubyMethod() {
                @Override
                public RubyObject call(CallContext context, RubyObject... args) {
                    throw new NullPointerException("nil method " + name);
                }

                @Override
                public int visibility() {
                    throw new NullPointerException("nil method " + name);
                }
            };
        }
        return Optional.of(method);
    }

    // go: object.methodSet.Set
    public void set(String name, RubyMethod method) {
        methods.put(name, method);
    }
}
