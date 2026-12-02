package object;

import java.util.Map;
import java.util.Optional;

// go: object.Hash
public final class Hash implements RubyObject, hashable {
    Map<hashKey, hashPair> hashMap;

    // go: object.Hash.init
    void init() {
        throw new Error("TODO: object.Hash.init");
    }

    // go: object.Hash.Set
    public RubyObject set(RubyObject key, RubyObject value) {
        throw new Error("TODO: object.Hash.Set");
    }

    // go: object.Hash.Get
    public Optional<RubyObject> get(RubyObject key) {
        throw new Error("TODO: object.Hash.Get");
    }

    // go: object.Hash.Map
    public Map<RubyObject, RubyObject> map() {
        throw new Error("TODO: object.Hash.Map");
    }

    // go: object.Hash.Type
    public String type() {
        throw new Error("TODO: object.Hash.Type");
    }

    // go: object.Hash.Inspect
    public String inspect() {
        throw new Error("TODO: object.Hash.Inspect");
    }

    // go: object.Hash.Class
    public RubyClass class_() {
        throw new Error("TODO: object.Hash.Class");
    }

    // go: object.Hash.hashKey
    public hashKey hashKey() {
        throw new Error("TODO: object.Hash.hashKey");
    }
}
