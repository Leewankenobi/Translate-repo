package object;

import java.util.Map;
import java.util.Optional;

/** extendedObject is a wrapper object for an object extended by methods. */
// go: object.extendedObject
final class extendedObject implements extendableRubyObject, Environment {
    public RubyObject rubyObject; // embedded RubyObject
    eigenclass class_;
    public Environment environment; // embedded Environment

    // go: object.extendedObject.Class
    public RubyClass class_() {
        throw new Error("TODO: object.extendedObject.Class");
    }

    // go: object.extendedObject.addMethod
    public void addMethod(String name, RubyMethod method) {
        throw new Error("TODO: object.extendedObject.addMethod");
    }

    // Promoted methods of the embedded RubyObject (no Go declaration of their own).
    @Override
    public String inspect() {
        return rubyObject.inspect();
    }

    @Override
    public String type() {
        return rubyObject.type();
    }

    // Promoted methods of the embedded Environment (no Go declaration of their own).
    @Override
    public Optional<RubyObject> get(String key) {
        return environment.get(key);
    }

    @Override
    public Map<String, RubyObject> getAll() {
        return environment.getAll();
    }

    @Override
    public RubyObject set(String key, RubyObject object) {
        return environment.set(key, object);
    }

    @Override
    public RubyObject unset(String key) {
        return environment.unset(key);
    }

    @Override
    public RubyObject setGlobal(String name, RubyObject val) {
        return environment.setGlobal(name, val);
    }

    @Override
    public Environment outer() {
        return environment.outer();
    }

    @Override
    public Environment clone() {
        return environment.clone();
    }
}
