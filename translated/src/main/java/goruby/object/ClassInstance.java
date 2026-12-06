package goruby.object;

// go: object.classInstance
final class ClassInstance implements RubyObject {
    public RubyClassObject class_;

    // go: object.classInstance.Inspect
    @Override
    public String inspect() {
        // Go: fmt.Sprintf("#<%s:%p>", o.class.Inspect(), o)
        String pointer = "0x" + Integer.toHexString(System.identityHashCode(this));
        return "#<" + class_.inspect() + ":" + pointer + ">";
    }

    // go: object.classInstance.Type
    @Override
    public Type type() {
        return Type.CLASS_INSTANCE_OBJ;
    }

    // go: object.classInstance.Class
    @Override
    public RubyClass class_() {
        return class_;
    }
}
