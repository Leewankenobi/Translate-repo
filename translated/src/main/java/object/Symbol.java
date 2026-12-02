package object;

// go: object.Symbol
public final class Symbol implements RubyObject, hashable {
    public String value = "";

    // go: object.Symbol.Inspect
    public String inspect() {
        throw new Error("TODO: object.Symbol.Inspect");
    }

    // go: object.Symbol.Type
    public String type() {
        throw new Error("TODO: object.Symbol.Type");
    }

    // go: object.Symbol.Class
    public RubyClass class_() {
        throw new Error("TODO: object.Symbol.Class");
    }

    // go: object.Symbol.hashKey
    public hashKey hashKey() {
        throw new Error("TODO: object.Symbol.hashKey");
    }
}
