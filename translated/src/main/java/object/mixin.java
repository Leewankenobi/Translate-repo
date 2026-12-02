package object;

import java.util.List;

// go: object.mixin
final class mixin implements RubyClassObject {
    public RubyClassObject rubyClassObject; // embedded RubyClassObject
    List<Module_> modules;

    // go: object.mixin.Methods
    public MethodSet methods() {
        throw new Error("TODO: object.mixin.Methods");
    }

    // Promoted methods of the embedded RubyClassObject (no Go declaration of their own).
    @Override
    public String inspect() {
        return rubyClassObject.inspect();
    }

    @Override
    public String type() {
        return rubyClassObject.type();
    }

    @Override
    public RubyClass class_() {
        return rubyClassObject.class_();
    }

    @Override
    public RubyClass superClass() {
        return rubyClassObject.superClass();
    }

    @Override
    public RubyObject new_(RubyObject... args) {
        return rubyClassObject.new_(args);
    }

    @Override
    public String name() {
        return rubyClassObject.name();
    }
}
