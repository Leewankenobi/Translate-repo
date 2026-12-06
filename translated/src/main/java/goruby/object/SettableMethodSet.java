package goruby.object;

/** A MethodSet which can be mutated by setting methods on it. */
// go: object.SettableMethodSet
public interface SettableMethodSet extends MethodSet {
    /** Sets method under name, overriding a prior one. */
    void set(String name, RubyMethod method);
}
