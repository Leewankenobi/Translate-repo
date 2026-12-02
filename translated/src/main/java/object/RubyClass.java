package object;

/** RubyClass represents a class in Ruby. */
// go: object.RubyClass
public interface RubyClass {
    MethodSet methods();

    RubyClass superClass();

    RubyObject new_(RubyObject... args);

    String name();
}
