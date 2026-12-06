package goruby.object;

/** Represents a Boolean object in Ruby. */
// go: object.Boolean
public final class Boolean_ implements RubyObject, Hashable {
    public boolean value;

    // go: object.Boolean.Inspect
    @Override
    public String inspect() {
        return String.valueOf(value);
    }

    // go: object.Boolean.Type
    @Override
    public Type type() {
        return Type.BOOLEAN_OBJ;
    }

    // go: object.Boolean.Class
    @Override
    public RubyClass class_() {
        if (value) {
            return Objects.trueClass;
        }
        return Objects.falseClass;
    }

    // go: object.Boolean.hashKey
    @Override
    public HashKey hashKey() {
        long bits = value ? 1L : 0L;
        return new HashKey(type(), bits);
    }
}
