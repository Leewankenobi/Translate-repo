package object;

// go: object.Object
public final class Object_ implements RubyObject {
    // Go blank uniqueness field omitted: Java objects are always distinct.

    // go: object.Object.Inspect
    public String inspect() {
        throw new Error("TODO: object.Object.Inspect");
    }

    // go: object.Object.Type
    public String type() {
        throw new Error("TODO: object.Object.Type");
    }

    // go: object.Object.Class
    public RubyClass class_() {
        throw new Error("TODO: object.Object.Class");
    }
}
