package goruby.object;

/** A Symbol represents a symbol in Ruby. */
// go: object.Symbol
public final class Symbol implements RubyObject, Hashable {
    public String value = "";

    // go: object.Symbol.Inspect
    @Override
    public String inspect() {
        return ":" + value;
    }

    // go: object.Symbol.Type
    @Override
    public Type type() {
        return Type.SYMBOL_OBJ;
    }

    // go: object.Symbol.Class
    @Override
    public RubyClass class_() {
        return Objects.symbolClass;
    }

    // go: object.Symbol.hashKey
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
