package object;

import java.util.Map;
import java.util.Optional;

/** MethodSet represents a set of methods. */
// go: object.MethodSet
public interface MethodSet {
    /** Get returns the method found for name; empty if no method was found. */
    Optional<RubyMethod> get(String name);

    /** GetAll returns a map of name to methods representing the MethodSet. */
    Map<String, RubyMethod> getAll();
}
