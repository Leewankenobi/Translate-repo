package goruby.object;

import java.util.*;

/** Wrapper object for an object extended by methods. */
// go: object.extendedObject
final class ExtendedObject implements ExtendableRubyObject, Environment {
    /** Embedded RubyObject. */
    RubyObject rubyObject;
    Eigenclass class_;
    /** Embedded Environment. */
    Environment environment;

    // go: object.extendedObject.Class
    @Override
    public RubyClass class_() {
        return class_;
    }

    // go: object.extendedObject.addMethod
    @Override
    public void addMethod(String name, RubyMethod method) {
        class_.addMethod(name, method);
    }

    // Promoted methods of the embedded RubyObject (no Go id; plain delegation).
    @Override
    public String inspect() { return rubyObject.inspect(); }

    @Override
    public Type type() { return rubyObject.type(); }

    // Promoted methods of the embedded Environment (no Go id; plain delegation).
    @Override
    public Optional<RubyObject> get(String key) { return environment.get(key); }
    @Override
    public Map<String, RubyObject> getAll() { return environment.getAll(); }
    @Override
    public RubyObject set(String key, RubyObject object) { return environment.set(key, object); }
    @Override
    public RubyObject unset(String key) { return environment.unset(key); }
    @Override
    public RubyObject setGlobal(String name, RubyObject val) { return environment.setGlobal(name, val); }
    @Override
    public Environment outer() { return environment.outer(); }
    @Override
    public Environment clone() { return environment.clone(); }
}
