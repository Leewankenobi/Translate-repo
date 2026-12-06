package goruby.object;

import java.util.*;

/** A Ruby Class object. */
// go: object.class
final class Class_ implements RubyClassObject, Hashable, Extendable, Environment {
    String name = "";
    RubyClass superClass;
    RubyClass class_;
    SettableMethodSet instanceMethods;
    Objects.Builder builder;
    /** Embedded Environment. */
    Environment environment;

    // go: object.class.Inspect
    @Override
    public String inspect() {
        return name;
    }

    // go: object.class.Type
    @Override
    public Type type() {
        return Type.CLASS_OBJ;
    }

    // go: object.class.Class
    @Override
    public RubyClass class_() {
        if (class_ != null) {
            return class_;
        }
        return Objects.classClass;
    }

    // go: object.class.SuperClass
    @Override
    public RubyClass superClass() {
        return superClass;
    }

    // go: object.class.Methods
    @Override
    public MethodSet methods() {
        return instanceMethods;
    }

    // go: object.class.hashKey
    @Override
    public HashKey hashKey() {
        // FNV-1a 64-bit over the UTF-8 bytes of the name (fnv.New64a).
        long h = 0xcbf29ce484222325L;
        for (byte b : name.getBytes(java.nio.charset.StandardCharsets.UTF_8)) {
            h ^= (b & 0xff);
            h *= 0x100000001b3L;
        }
        return new HashKey(type(), h);
    }

    // go: object.class.addMethod
    @Override
    public void addMethod(String name, RubyMethod method) {
        instanceMethods.set(name, method);
    }

    // go: object.class.New
    @Override
    public RubyObject new_(RubyObject... args) {
        // Go calls c.builder(c) without the arguments; they are ignored here too.
        return builder.apply(this);
    }

    // go: object.class.Name
    @Override
    public String name() {
        return name;
    }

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
