package interpreter;

// go: interpreter.Interpreter
public interface Interpreter {
    object.RubyObject interpret(String filename, Object input);
}
