package goruby.interpreter;

import goruby.object.RubyObject;
import java.io.IOException;

/** Defines the methods of an interpreter. */
// go: interpreter.Interpreter
public interface Interpreter {
    RubyObject interpret(String filename, Object input) throws IOException;
}
