package goruby.object;

import java.util.*;

/** A Hash represents a Ruby Hash. */
// go: object.Hash
public final class Hash implements RubyObject, Hashable {
    Map<HashKey, HashPair> hashMap = new LinkedHashMap<>();

    // go: object.Hash.init
    // Go's init() is lazy map creation; the field already starts as an empty map,
    // so this only re-creates it if something set it to null.
    void init() {
        if (hashMap == null) {
            hashMap = new LinkedHashMap<>();
        }
    }

    // go: object.Hash.Set
    public RubyObject set(RubyObject key, RubyObject value) {
        init();
        hashMap.put(Objects.hash(key), new HashPair(key, value));
        return value;
    }

    // go: object.Hash.Get
    // A stored Go nil cannot be told from a missing key (accepted, per conventions).
    public Optional<RubyObject> get(RubyObject key) {
        HashPair v = hashMap.get(Objects.hash(key));
        if (v == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(v.value());
    }

    // go: object.Hash.Map
    public Map<RubyObject, RubyObject> map() {
        Map<RubyObject, RubyObject> hashmap = new LinkedHashMap<>();
        for (HashPair v : hashMap.values()) {
            hashmap.put(v.key(), v.value());
        }
        return hashmap;
    }

    // go: object.Hash.Type
    @Override
    public Type type() {
        return Type.HASH_OBJ;
    }

    // go: object.Hash.Inspect
    @Override
    public String inspect() {
        List<String> elems = new ArrayList<>();
        for (HashPair v : hashMap.values()) {
            elems.add(quote(v.key().inspect()) + " => " + quote(v.value().inspect()));
        }
        return "{" + String.join(", ", elems) + "}";
    }

    // Go fmt %q on a string (strconv.Quote-style escaping)
    private static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case 0x07 -> sb.append("\\a");
                case 0x0B -> sb.append("\\v");
                default -> {
                    if (c < 0x20 || c == 0x7F) {
                        sb.append(String.format("\\x%02x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    // go: object.Hash.Class
    @Override
    public RubyClass class_() {
        return Objects.hashClass;
    }

    // go: object.Hash.hashKey
    // FNV-1a 64-bit over the bytes of each key (fnv.New64a), in map iteration order.
    @Override
    public HashKey hashKey() {
        long h = 0xcbf29ce484222325L;
        for (HashKey k : hashMap.keySet()) {
            for (byte b : k.bytes()) {
                h ^= (b & 0xff);
                h *= 0x100000001b3L;
            }
        }
        return new HashKey(type(), h);
    }
}
