package object;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

/** class represents a Ruby Class object. */
// go: object.class
final class class_ implements RubyClassObject, extendable, hashable, Environment {
    String name = "";
    RubyClass superClass;
    RubyClass class_;
    SettableMethodSet instanceMethods;
    BuilderFunc builder;
    public Environment environment; // embedded Environment

    // go: object.class.Inspect
    public String inspect() {
        return name;
    }

    // go: object.class.Type
    public String type() {
        return ObjectPackage.CLASS_OBJ;
    }

    // go: object.class.Class
    public RubyClass class_() {
        if (class_ != null) {
            return class_;
        }
        return ObjectPackage.classClass;
    }

    // go: object.class.SuperClass
    public RubyClass superClass() {
        return superClass;
    }

    // go: object.class.Methods
    public MethodSet methods() {
        return instanceMethods;
    }

    // go: object.class.hashKey
    public hashKey hashKey() {
        // FNV-1a 64, as Go's hash/fnv New64a over the UTF-8 bytes of the name.
        long h = 0xcbf29ce484222325L;
        for (byte b : name.getBytes(StandardCharsets.UTF_8)) {
            h ^= (b & 0xffL);
            h *= 0x100000001b3L;
        }
        return new hashKey(type(), h);
    }

    // go: object.class.addMethod
    public void addMethod(String name, RubyMethod method) {
        instanceMethods.set(name, method);
    }

    // go: object.class.New
    public RubyObject new_(RubyObject... args) {
        return builder.invoke(this);
    }

    // go: object.class.Name
    public String name() {
        return name;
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
