package evaluator;

import java.util.ArrayList;

// go: evaluator.rubyObjects
final class rubyObjects extends ArrayList<object.RubyObject> implements object.RubyObject {

    // go: evaluator.rubyObjects.Inspect
    @Override
    public String inspect() {
        throw new Error("TODO: evaluator.rubyObjects.Inspect");
    }

    // go: evaluator.rubyObjects.Type
    @Override
    public String type() {
        throw new Error("TODO: evaluator.rubyObjects.Type");
    }

    // go: evaluator.rubyObjects.Class
    @Override
    public object.RubyClass class_() {
        throw new Error("TODO: evaluator.rubyObjects.Class");
    }
}
