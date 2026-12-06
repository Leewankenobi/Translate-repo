package goruby.object;

import java.util.*;

/** A File represents the Ruby class File. */
// go: object.File
public final class File implements RubyObject {
    public Map<RubyObject, RubyObject> map = new LinkedHashMap<>();

    // go: object.File.Type
    @Override
    public Type type() {
        return Type.OBJECT_OBJ;
    }

    // go: object.File.Inspect
    @Override
    public String inspect() {
        return "";
    }

    // go: object.File.Class
    @Override
    public RubyClass class_() {
        return Objects.fileClass;
    }
}
