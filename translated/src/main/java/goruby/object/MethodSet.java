package goruby.object;

import java.util.*;

/** Represents a set of methods. */
// go: object.MethodSet
public interface MethodSet {
    /** Returns the method found for name; empty if there is none. */
    Optional<RubyMethod> get(String name);

    /** Returns a map of name to methods representing the MethodSet. */
    Map<String, RubyMethod> getAll();
}
