package goruby.object;

import java.nio.charset.StandardCharsets;

/** Key of a Hash entry. Value type, usable as map key. */
// go: object.hashKey
record HashKey(Type type, long value) {
    // go: object.hashKey.bytes
    byte[] bytes() {
        byte[] typeBytes = type.value().getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[typeBytes.length + 1];
        System.arraycopy(typeBytes, 0, out, 0, typeBytes.length);
        out[typeBytes.length] = (byte) value;
        return out;
    }
}
