package object;

/** Boolean represents a Boolean object in Ruby. */
// go: object.Boolean
public final class Boolean_ implements RubyObject, hashable {
    public boolean value;

    // go: object.Boolean.Inspect
    public String inspect() {
        return String.valueOf(value);
    }

    // go: object.Boolean.Type
    public String type() {
        return ObjectPackage.BOOLEAN_OBJ;
    }

    // go: object.Boolean.Class
    public RubyClass class_() {
        if (value) {
            return ObjectPackage.trueClass;
        }
        return ObjectPackage.falseClass;
    }

    // go: object.Boolean.hashKey
    public hashKey hashKey() {
        long hash = value ? 1 : 0;
        return new hashKey(type(), hash);
    }
}
