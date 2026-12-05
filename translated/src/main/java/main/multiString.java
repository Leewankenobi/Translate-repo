package main;

import java.util.ArrayList;

// go: ..multiString
final class multiString extends ArrayList<String> {
    // go: ..multiString.String
    public String string() {
        String out = "";
        for (String s : this) {
            out += s;
        }
        return out;
    }

    @Override
    public String toString() {
        return string();
    }

    // go: ..multiString.Set
    public void set(String s) {
        this.add(s);
    }
}
