package object;

import java.util.List;
import java.util.stream.Collectors;

/** An Array represents a Ruby Array. */
// go: object.Array
public final class Array implements RubyObject, hashable {
    public List<RubyObject> elements;

    // go: object.Array.Type
    public String type() {
        return ObjectPackage.ARRAY_OBJ;
    }

    // go: object.Array.Inspect
    public String inspect() {
        // A nil Go slice has length 0, so a null list inspects as "[]".
        List<RubyObject> elems = elements == null ? List.of() : elements;
        return "[" + elems.stream().map(RubyObject::inspect).collect(Collectors.joining(", ")) + "]";
    }

    // go: object.Array.Class
    public RubyClass class_() {
        return ObjectPackage.arrayClass;
    }

    // go: object.Array.hashKey
    public hashKey hashKey() {
        // FNV-1a 64, as Go's hash/fnv New64a: each element's key bytes are written in order.
        long h = 0xcbf29ce484222325L;
        if (elements != null) {
            for (RubyObject e : elements) {
                for (byte b : ObjectPackage.hash(e).bytes()) {
                    h ^= (b & 0xffL);
                    h *= 0x100000001b3L;
                }
            }
        }
        return new hashKey(type(), h);
    }
}
