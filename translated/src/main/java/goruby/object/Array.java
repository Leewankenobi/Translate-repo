package goruby.object;

import java.util.*;

/** An Array represents a Ruby Array. */
// go: object.Array
public final class Array implements RubyObject, Hashable {
    public List<RubyObject> elements = new ArrayList<>();

    // go: object.Array.Type
    @Override
    public Type type() {
        return Type.ARRAY_OBJ;
    }

    // go: object.Array.Inspect
    @Override
    public String inspect() {
        List<String> elems = new ArrayList<>(elements.size());
        for (RubyObject elem : elements) {
            elems.add(elem.inspect());
        }
        return "[" + String.join(", ", elems) + "]";
    }

    // go: object.Array.Class
    @Override
    public RubyClass class_() {
        return Objects.arrayClass;
    }

    // go: object.Array.hashKey
    @Override
    public HashKey hashKey() {
        // FNV-1a 64-bit over the bytes of each element's hash key (fnv.New64a).
        long h = 0xcbf29ce484222325L;
        for (RubyObject e : elements) {
            for (byte b : Objects.hash(e).bytes()) {
                h ^= (b & 0xff);
                h *= 0x100000001b3L;
            }
        }
        return new HashKey(type(), h);
    }
}
