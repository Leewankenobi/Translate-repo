package object;

// go: object.nilObject
final class nilObject implements RubyObject {

    // go: object.nilObject.Inspect
    public String inspect() {
        throw new Error("TODO: object.nilObject.Inspect");
    }

    // go: object.nilObject.Type
    public String type() {
        throw new Error("TODO: object.nilObject.Type");
    }

    // go: object.nilObject.Class
    public RubyClass class_() {
        throw new Error("TODO: object.nilObject.Class");
    }
}
