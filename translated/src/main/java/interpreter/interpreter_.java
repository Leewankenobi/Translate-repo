package interpreter;

// go: interpreter.interpreter
final class interpreter_ implements Interpreter {
    object.Environment environment;

    // go: interpreter.interpreter.Interpret
    @Override
    public object.RubyObject interpret(String filename, Object input) {
        throw new Error("TODO: interpreter.interpreter.Interpret");
    }
}
