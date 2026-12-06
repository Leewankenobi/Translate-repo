package goruby.evaluator;

import goruby.object.RubyClass;
import goruby.object.RubyObject;
import goruby.object.Type;
import java.util.ArrayList;
import java.util.stream.Collectors;

// go: evaluator.rubyObjects
final class RubyObjects extends ArrayList<RubyObject> implements RubyObject {
    // go: evaluator.rubyObjects.Inspect
    @Override
    public String inspect() {
        return stream().map(RubyObject::inspect).collect(Collectors.joining(", "));
    }

    // go: evaluator.rubyObjects.Type
    @Override
    public Type type() {
        return new Type("");
    }

    // go: evaluator.rubyObjects.Class
    @Override
    public RubyClass class_() {
        return null;
    }
}
