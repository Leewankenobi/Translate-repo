package goruby.object;

import java.util.*;

// go: object.mixin
final class Mixin implements RubyClassObject {
    /** Embedded RubyClassObject. */
    RubyClassObject rubyClassObject;
    List<Module_> modules = new ArrayList<>();

    // go: object.mixin.Methods
    @Override
    public MethodSet methods() {
        Map<String, RubyMethod> methods = new LinkedHashMap<>();
        for (Module_ mod : modules) {
            methods.putAll(mod.class_().methods().getAll());
        }
        methods.putAll(rubyClassObject.methods().getAll());
        return Objects.newMethodSet(methods);
    }

    // Promoted methods of the embedded RubyClassObject (no Go id; plain delegation).
    @Override
    public String inspect() { return rubyClassObject.inspect(); }

    @Override
    public Type type() { return rubyClassObject.type(); }

    @Override
    public RubyClass class_() { return rubyClassObject.class_(); }

    @Override
    public RubyClass superClass() { return rubyClassObject.superClass(); }

    @Override
    public RubyObject new_(RubyObject... args) { return rubyClassObject.new_(args); }

    @Override
    public String name() { return rubyClassObject.name(); }
}
