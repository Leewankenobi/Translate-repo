package evaluator;

import java.util.ArrayList;
import java.util.stream.Collectors;

// go: evaluator.rubyObjects
final class rubyObjects extends ArrayList<object.RubyObject> implements object.RubyObject {

    // go: evaluator.rubyObjects.Inspect
    @Override
    public String inspect() {
        return this.stream()
                .map(object.RubyObject::inspect)
                .collect(Collectors.joining(", "));
    }

    // go: evaluator.rubyObjects.Type
    @Override
    public String type() {
        return "";
    }

    // go: evaluator.rubyObjects.Class
    @Override
    public object.RubyClass class_() {
        return null;
    }
}
