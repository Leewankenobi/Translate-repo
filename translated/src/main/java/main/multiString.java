package main;

import java.util.ArrayList;

// go: ..multiString
final class multiString extends ArrayList<String> {
    // go: ..multiString.String
    public String string() {
        throw new Error("TODO: ..multiString.String");
    }

    @Override
    public String toString() {
        return string();
    }

    // go: ..multiString.Set
    public void set(String s) {
        throw new Error("TODO: ..multiString.Set");
    }
}
