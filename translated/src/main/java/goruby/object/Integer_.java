package goruby.object;

/** Represents an integer in Ruby. */
// go: object.Integer
public final class Integer_ implements RubyObject, Hashable {
    public long value;

    // go: object.Integer.Inspect
    @Override
    public String inspect() {
        return String.valueOf(value);
    }

    // go: object.Integer.Type
    @Override
    public Type type() {
        return Type.INTEGER_OBJ;
    }

    // go: object.Integer.Class
    @Override
    public RubyClass class_() {
        return Objects.integerClass;
    }

    // go: object.Integer.hashKey
    @Override
    public HashKey hashKey() {
        return new HashKey(type(), value);
    }
}
