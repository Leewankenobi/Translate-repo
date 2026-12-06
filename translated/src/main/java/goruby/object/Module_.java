package goruby.object;

import java.util.*;

/** A module in Ruby. */
// go: object.Module
public final class Module_ implements RubyObject, Hashable, Extendable, Environment {
    String name = "";
    Eigenclass class_;
    /** Embedded Environment. */
    Environment environment;

    // go: object.Module.Inspect
    @Override
    public String inspect() {
        return name;
    }

    // go: object.Module.Type
    @Override
    public Type type() {
        return Type.MODULE_OBJ;
    }

    // go: object.Module.Class
    @Override
    public RubyClass class_() {
        if (class_ != null) {
            return class_;
        }
        return Objects.moduleClass;
    }

    // go: object.Module.hashKey
    // FNV-1a 64-bit over the UTF-8 bytes of the name (fnv.New64a).
    @Override
    public HashKey hashKey() {
        long h = 0xcbf29ce484222325L;
        for (byte b : name.getBytes(java.nio.charset.StandardCharsets.UTF_8)) {
            h ^= (b & 0xff);
            h *= 0x100000001b3L;
        }
        return new HashKey(type(), h);
    }

    // go: object.Module.addMethod
    @Override
    public void addMethod(String name, RubyMethod method) {
        class_.addMethod(name, method);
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
