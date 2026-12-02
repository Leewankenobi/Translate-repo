package object;

// go: object.String
public final class String_ implements RubyObject, hashable {
    public String value = "";

    // go: object.String.Inspect
    public String inspect() {
        throw new Error("TODO: object.String.Inspect");
    }

    // go: object.String.Type
    public String type() {
        throw new Error("TODO: object.String.Type");
    }

    // go: object.String.Class
    public RubyClass class_() {
        throw new Error("TODO: object.String.Class");
    }

    // go: object.String.hashKey
    public hashKey hashKey() {
        throw new Error("TODO: object.String.hashKey");
    }
}
