package object;

/** Value struct: record gives equality and hashing, so it works as a map key. */
// go: object.hashKey
record hashKey(String type, long value) {

    // go: object.hashKey.bytes
    byte[] bytes() {
        throw new Error("TODO: object.hashKey.bytes");
    }

    /** Go prints a struct as {@code {f1 f2}}; value is unsigned. */
    @Override
    public String toString() {
        return "{" + type + " " + Long.toUnsignedString(value) + "}";
    }
}
