package object;

/** basicObject represents a basicObject object in Ruby. (Go blank uniqueness field omitted: Java objects are always distinct.) */
// go: object.basicObject
final class basicObject implements RubyObject {

    // go: object.basicObject.Inspect
    public String inspect() {
        throw new Error("TODO: object.basicObject.Inspect");
    }

    // go: object.basicObject.Type
    public String type() {
        throw new Error("TODO: object.basicObject.Type");
    }

    // go: object.basicObject.Class
    public RubyClass class_() {
        throw new Error("TODO: object.basicObject.Class");
    }
}
