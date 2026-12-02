package object;

// go: object.classInstance
final class classInstance implements RubyObject {
    RubyClassObject class_;

    // go: object.classInstance.Inspect
    public String inspect() {
        throw new Error("TODO: object.classInstance.Inspect");
    }

    // go: object.classInstance.Class
    public RubyClass class_() {
        throw new Error("TODO: object.classInstance.Class");
    }

    // go: object.classInstance.Type
    public String type() {
        throw new Error("TODO: object.classInstance.Type");
    }
}
