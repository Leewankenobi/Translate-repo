package interpreter;

// go: interpreter.interpreter
final class interpreter_ implements Interpreter {
    object.Environment environment;

    // go: interpreter.interpreter.Interpret
    @Override
    public object.RubyObject interpret(String filename, Object input) {
        ast.Program node;
        try {
            node = parser.ParserPackage.parseFile(new go.token.FileSet(), filename, input, 0);
        } catch (RuntimeException e) {
            throw object.ObjectPackage.newSyntaxError(e);
        }
        return evaluator.EvaluatorPackage.eval(node, environment);
    }
}
