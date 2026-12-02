package object;

import java.util.Map;

// go: object.File
public final class File implements RubyObject {
    public Map<RubyObject, RubyObject> map;

    // go: object.File.Type
    public String type() {
        throw new Error("TODO: object.File.Type");
    }

    // go: object.File.Inspect
    public String inspect() {
        throw new Error("TODO: object.File.Inspect");
    }

    // go: object.File.Class
    public RubyClass class_() {
        throw new Error("TODO: object.File.Class");
    }
}
