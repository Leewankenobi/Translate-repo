package goruby.main;

import java.util.ArrayList;

// go: ..multiString
final class MultiString extends ArrayList<String> {
    // go: ..multiString.String
    @Override
    public String toString() {
        return String.join("", this);
    }

    // go: ..multiString.Set
    void set(String s) {
        add(s);
    }
}
