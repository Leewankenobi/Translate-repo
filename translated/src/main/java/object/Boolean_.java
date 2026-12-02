package object;

/** Boolean represents a Boolean object in Ruby. */
// go: object.Boolean
public final class Boolean_ implements RubyObject, hashable {
    public boolean value;

    // go: object.Boolean.Inspect
    public String inspect() {
        throw new Error("TODO: object.Boolean.Inspect");
    }

    // go: object.Boolean.Type
    public String type() {
        throw new Error("TODO: object.Boolean.Type");
    }

    // go: object.Boolean.Class
    public RubyClass class_() {
        throw new Error("TODO: object.Boolean.Class");
    }

    // go: object.Boolean.hashKey
    public hashKey hashKey() {
        throw new Error("TODO: object.Boolean.hashKey");
    }
}
