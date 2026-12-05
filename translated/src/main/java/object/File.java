package object;

import java.util.Map;

// go: object.File
public final class File implements RubyObject {
    public Map<RubyObject, RubyObject> map;

    // go: object.File.Type
    public String type() {
        return ObjectPackage.OBJECT_OBJ;
    }

    // go: object.File.Inspect
    public String inspect() {
        return "";
    }

    // go: object.File.Class
    public RubyClass class_() {
        return ObjectPackage.fileClass;
    }
}
