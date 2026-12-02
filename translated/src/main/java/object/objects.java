package object;

import java.util.ArrayList;
import java.util.List;

// go: object.objects
final class objects extends ArrayList<RubyObject> {

    // go: object.objects.String
    public String string() {
        throw new Error("TODO: object.objects.String");
    }

    /** Go prints through String. */
    @Override
    public String toString() {
        return string();
    }
}
