package object;

// go: object.Integer
public final class Integer_ implements RubyObject, hashable {
    public long value;

    // go: object.Integer.Inspect
    public String inspect() {
        throw new Error("TODO: object.Integer.Inspect");
    }

    // go: object.Integer.Type
    public String type() {
        throw new Error("TODO: object.Integer.Type");
    }

    // go: object.Integer.Class
    public RubyClass class_() {
        throw new Error("TODO: object.Integer.Class");
    }

    // go: object.Integer.hashKey
    public hashKey hashKey() {
        throw new Error("TODO: object.Integer.hashKey");
    }
}
