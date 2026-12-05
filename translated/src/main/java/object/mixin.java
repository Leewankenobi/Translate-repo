package object;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// go: object.mixin
final class mixin implements RubyClassObject {
    public RubyClassObject rubyClassObject; // embedded RubyClassObject
    List<Module_> modules;

    // go: object.mixin.Methods
    public MethodSet methods() {
        Map<String, RubyMethod> methods = new HashMap<>();
        if (modules != null) {
            for (Module_ mod : modules) {
                MethodSet moduleMethods = mod.class_().methods();
                methods.putAll(moduleMethods.getAll());
            }
        }
        methods.putAll(rubyClassObject.methods().getAll());
        return ObjectPackage.newMethodSet(methods);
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
