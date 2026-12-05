package object;

import java.nio.charset.StandardCharsets;

// go: object.String
public final class String_ implements RubyObject, hashable {
    public String value = "";

    // go: object.String.Inspect
    public String inspect() {
        return value;
    }

    // go: object.String.Type
    public String type() {
        return ObjectPackage.STRING_OBJ;
    }

    // go: object.String.Class
    public RubyClass class_() {
        return ObjectPackage.stringClass;
    }

    // go: object.String.hashKey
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
