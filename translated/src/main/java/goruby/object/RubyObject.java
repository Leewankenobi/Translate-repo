package goruby.object;

/** Represents an object in Ruby. */
// go: object.RubyObject
public interface RubyObject extends Inspectable {
    Type type();

    RubyClass class_();
}
