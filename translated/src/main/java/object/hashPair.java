package object;

/** Value struct: record. */
// go: object.hashPair
record hashPair(RubyObject key, RubyObject value) {

    /** Go prints a struct as {@code {f1 f2}}; objects print through their Inspect. */
    @Override
    public String toString() {
        return "{" + key + " " + value + "}";
    }
}
