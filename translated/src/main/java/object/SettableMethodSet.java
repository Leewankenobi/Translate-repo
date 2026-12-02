package object;

/** SettableMethodSet represents a MethodSet which can be mutated by setting methods on it. */
// go: object.SettableMethodSet
public interface SettableMethodSet extends MethodSet {
    /** Set will set method to key name. If there was a method prior defined under name it will be overridden. */
    void set(String name, RubyMethod method);
}
