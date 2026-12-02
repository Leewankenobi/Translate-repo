package object;

import java.util.Map;
import java.util.Optional;

// go: object.methodSet
final class methodSet_ implements SettableMethodSet {
    Map<String, RubyMethod> methods;

    // go: object.methodSet.GetAll
    public Map<String, RubyMethod> getAll() {
        throw new Error("TODO: object.methodSet.GetAll");
    }

    // go: object.methodSet.Get
    public Optional<RubyMethod> get(String name) {
        throw new Error("TODO: object.methodSet.Get");
    }

    // go: object.methodSet.Set
    public void set(String name, RubyMethod method) {
        throw new Error("TODO: object.methodSet.Set");
    }
}
