package object;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

// go: object.Module
public final class Module_ implements RubyObject, extendable, hashable, Environment {
    String name = "";
    eigenclass class_;
    public Environment environment; // embedded Environment

    // go: object.Module.Inspect
    public String inspect() {
        return name;
    }

    // go: object.Module.Type
    public String type() {
        return ObjectPackage.MODULE_OBJ;
    }

    // go: object.Module.Class
    public RubyClass class_() {
        if (class_ != null) {
            return class_;
        }
        return ObjectPackage.moduleClass;
    }

    // go: object.Module.hashKey
    public hashKey hashKey() {
        // FNV-1a 64, as Go's hash/fnv New64a over the UTF-8 bytes of the name.
        long h = 0xcbf29ce484222325L;
        for (byte b : name.getBytes(StandardCharsets.UTF_8)) {
            h ^= (b & 0xffL);
            h *= 0x100000001b3L;
        }
        return new hashKey(type(), h);
    }

    // go: object.Module.addMethod
    public void addMethod(String name, RubyMethod method) {
        class_.addMethod(name, method);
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
