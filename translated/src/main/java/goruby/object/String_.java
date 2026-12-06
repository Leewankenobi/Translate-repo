package goruby.object;

/** Represents a string in Ruby. */
// go: object.String
public final class String_ implements RubyObject, Hashable {
    public String value = "";

    // go: object.String.Inspect
    @Override
    public String inspect() {
        return value;
    }

    // go: object.String.Type
    @Override
    public Type type() {
        return Type.STRING_OBJ;
    }

    // go: object.String.Class
    @Override
    public RubyClass class_() {
        return Objects.stringClass;
    }

    // go: object.String.hashKey
    @Override
    public HashKey hashKey() {
        // FNV-1a 64-bit over the UTF-8 bytes of the value (fnv.New64a).
        long h = 0xcbf29ce484222325L;
        for (byte b : value.getBytes(java.nio.charset.StandardCharsets.UTF_8)) {
            h ^= (b & 0xff);
            h *= 0x100000001b3L;
        }
        return new HashKey(type(), h);
    }
}
