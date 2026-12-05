package object;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// go: object.Hash
public final class Hash implements RubyObject, hashable {
    Map<hashKey, hashPair> hashMap;

    // go: object.Hash.init
    void init() {
        if (hashMap == null) {
            hashMap = new HashMap<>();
        }
    }

    // go: object.Hash.Set
    public RubyObject set(RubyObject key, RubyObject value) {
        init();
        hashMap.put(ObjectPackage.hash(key), new hashPair(key, value));
        return value;
    }

    // go: object.Hash.Get
    public Optional<RubyObject> get(RubyObject key) {
        // Reading a Go nil map yields nothing, so a null map is simply absent.
        hashPair pair = hashMap == null ? null : hashMap.get(ObjectPackage.hash(key));
        return Optional.ofNullable(pair).map(hashPair::value);
    }

    // go: object.Hash.Map
    public Map<RubyObject, RubyObject> map() {
        Map<RubyObject, RubyObject> hashmap = new HashMap<>();
        if (hashMap != null) {
            for (hashPair v : hashMap.values()) {
                hashmap.put(v.key(), v.value());
            }
        }
        return hashmap;
    }

    // go: object.Hash.Type
    public String type() {
        return ObjectPackage.HASH_OBJ;
    }

    // go: object.Hash.Inspect
    public String inspect() {
        List<String> elems = new ArrayList<>();
        if (hashMap != null) {
            for (hashPair v : hashMap.values()) {
                // Go's %q: strconv.Quote-style double-quoted strings
                elems.add(quoteGo(v.key().inspect()) + " => " + quoteGo(v.value().inspect()));
            }
        }
        return "{" + String.join(", ", elems) + "}";
    }

    /** Go's %q on a string (strconv.Quote, ASCII control characters escaped). */
    private static String quoteGo(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\u0007' -> sb.append("\\a");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\u000b' -> sb.append("\\v");
                default -> {
                    if (c < 0x20 || c == 0x7f) {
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
    public RubyClass class_() {
        return ObjectPackage.hashClass;
    }

    // go: object.Hash.hashKey
    public hashKey hashKey() {
        // FNV-1a 64, as Go's hash/fnv New64a: each key's bytes are written in map iteration order.
        long h = 0xcbf29ce484222325L;
        if (hashMap != null) {
            for (hashKey k : hashMap.keySet()) {
                for (byte b : k.bytes()) {
                    h ^= (b & 0xffL);
                    h *= 0x100000001b3L;
                }
            }
        }
        return new hashKey(type(), h);
    }
}
