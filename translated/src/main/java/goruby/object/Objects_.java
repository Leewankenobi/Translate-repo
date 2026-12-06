package goruby.object;

import java.util.*;

/** Named slice `objects` ([]RubyObject). */
// go: object.objects
final class Objects_ extends ArrayList<RubyObject> {
    // go: object.objects.String
    @Override
    public String toString() {
        // Go's fmt.Sprintf("%s", []string) prints the elements space-separated in brackets.
        List<String> out = new ArrayList<>(size());
        for (RubyObject v : this) {
            out.add(v.inspect());
        }
        return "[" + String.join(" ", out) + "]";
    }
}
