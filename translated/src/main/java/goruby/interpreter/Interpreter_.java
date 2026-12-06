package goruby.interpreter;

import goruby.ast.Program;
import goruby.evaluator.Evaluators;
import goruby.gotoken.FileSet;
import goruby.object.Environment;
import goruby.object.Objects;
import goruby.object.RubyObject;
import goruby.parser.Errors;
import goruby.parser.Mode;
import goruby.parser.Parsers;
import java.io.IOException;

// go: interpreter.interpreter
final class Interpreter_ implements Interpreter {
    Environment environment = null;

    // go: interpreter.interpreter.Interpret
    @Override
    public RubyObject interpret(String filename, Object input) throws IOException {
        Program node;
        try {
            node = Parsers.parseFile(new FileSet(), filename, input, new Mode(0));
        } catch (Errors | IOException e) {
            throw Objects.newSyntaxError(e);
        }
        return Evaluators.eval(node, environment);
    }
}
