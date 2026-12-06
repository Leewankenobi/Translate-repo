package goruby.object;

import java.util.*;

// go: object.methodSet
final class MethodSet_ implements SettableMethodSet {
    Map<String, RubyMethod> methods = new LinkedHashMap<>();

    // go: object.methodSet.GetAll
    @Override
    public Map<String, RubyMethod> getAll() {
        Map<String, RubyMethod> copy = new LinkedHashMap<>();
        if (methods == null) {
            return copy;
        }
        for (Map.Entry<String, RubyMethod> e : methods.entrySet()) {
            copy.put(e.getKey(), e.getValue());
        }
        return copy;
    }

    // go: object.methodSet.Get
    @Override
    public Optional<RubyMethod> get(String name) {
        // Go: `method, ok := m.methods[name]`; a nil map is empty, a present key with a nil value is ok.
        if (methods == null || !methods.containsKey(name)) {
            return Optional.empty();
        }
        RubyMethod method = methods.get(name);
        if (method == null) {
            // Optional cannot hold null: stand in for a nil interface value, which panics when used.
            return Optional.of(new RubyMethod() {
                @Override
                public RubyObject call(CallContext context, RubyObject... args) {
                    throw new NullPointerException("nil RubyMethod");
                }

                @Override
                public MethodVisibility visibility() {
                    throw new NullPointerException("nil RubyMethod");
                }
            });
        }
        return Optional.of(method);
    }

    // go: object.methodSet.Set
    @Override
    public void set(String name, RubyMethod method) {
        methods.put(name, method);
    }
}
