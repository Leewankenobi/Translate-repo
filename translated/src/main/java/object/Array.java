package object;

import java.util.List;

/** An Array represents a Ruby Array. */
// go: object.Array
public final class Array implements RubyObject, hashable {
    public List<RubyObject> elements;

    // go: object.Array.Type
    public String type() {
        throw new Error("TODO: object.Array.Type");
    }

    // go: object.Array.Inspect
    public String inspect() {
        throw new Error("TODO: object.Array.Inspect");
    }

    // go: object.Array.Class
    public RubyClass class_() {
        throw new Error("TODO: object.Array.Class");
    }

    // go: object.Array.hashKey
    public hashKey hashKey() {
        throw new Error("TODO: object.Array.hashKey");
    }
}
