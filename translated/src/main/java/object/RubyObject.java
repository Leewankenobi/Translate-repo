package object;

/** RubyObject represents an object in Ruby. */
// go: object.RubyObject
public interface RubyObject extends inspectable {
    String type();

    RubyClass class_();
}
