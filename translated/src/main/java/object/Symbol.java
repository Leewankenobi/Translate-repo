package object;

import java.nio.charset.StandardCharsets;

// go: object.Symbol
public final class Symbol implements RubyObject, hashable {
    public String value = "";

    // go: object.Symbol.Inspect
    public String inspect() {
        return ":" + value;
    }

    // go: object.Symbol.Type
    public String type() {
        return ObjectPackage.SYMBOL_OBJ;
    }

    // go: object.Symbol.Class
    public RubyClass class_() {
        return ObjectPackage.symbolClass;
    }

    // go: object.Symbol.hashKey
    public hashKey hashKey() {
        // FNV-1a 64, as Go's hash/fnv New64a over the UTF-8 bytes of Value.
        long h = 0xcbf29ce484222325L;
        for (byte b : value.getBytes(StandardCharsets.UTF_8)) {
            h ^= (b & 0xffL);
            h *= 0x100000001b3L;
        }
        return new hashKey(type(), h);
    }
}
