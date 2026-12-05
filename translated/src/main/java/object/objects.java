package object;

import java.util.ArrayList;
import java.util.List;

// go: object.objects
final class objects extends ArrayList<RubyObject> {

    // go: object.objects.String
    public String string() {
        List<String> out = new ArrayList<>();
        for (RubyObject v : this) {
            out.add(v.inspect());
        }
        // Go's fmt "%s" on a []string prints "[a b c]"
        return "[" + String.join(" ", out) + "]";
    }

    /** Go prints through String. */
    @Override
    public String toString() {
        return string();
    }
}
