package goruby.repl;

import java.io.IOException;
import java.io.Writer;

// go: repl.repl
final class Repl_ implements Repl {
    Input input;
    Writer output;
    Prompt prompt;
    BufferedInterpreter interpreter;

    // go: repl.repl.Start
    @Override
    public void start() throws IOException {
        Prompt_ p = new Prompt_();
        prompt.setPrompt(p.prompt());
        while (true) {
            // Readline returns null at end of input (Go io.EOF): the repl exits.
            String line = input.readline();
            if (line == null) {
                break;
            }
            interpreter.interpretLine(line, output);
            prompt.setPrompt(p.prompt());
        }
    }
}
