package object;

// go: object.Integer
public final class Integer_ implements RubyObject, hashable {
    public long value;

    // go: object.Integer.Inspect
    public String inspect() {
        return Long.toString(value);
    }

    // go: object.Integer.Type
    public String type() {
        return ObjectPackage.INTEGER_OBJ;
    }

    // go: object.Integer.Class
    public RubyClass class_() {
        return ObjectPackage.integerClass;
    }

    // go: object.Integer.hashKey
    public hashKey hashKey() {
        return new hashKey(type(), value);
    }
}
