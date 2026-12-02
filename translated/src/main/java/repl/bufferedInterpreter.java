package repl;

// go: repl.bufferedInterpreter
final class bufferedInterpreter {
    interpreter.Interpreter interpreter;
    String buffer = "";
    int linecount;

    // go: repl.bufferedInterpreter.interpretLine
    void interpretLine(String line, java.io.Writer out) {
        throw new Error("TODO: repl.bufferedInterpreter.interpretLine");
    }

    // go: repl.bufferedInterpreter.preserveLineCount
    String preserveLineCount(String input) {
        throw new Error("TODO: repl.bufferedInterpreter.preserveLineCount");
    }

    // go: repl.bufferedInterpreter.getLines
    void getLines(String input) {
        throw new Error("TODO: repl.bufferedInterpreter.getLines");
    }
}
