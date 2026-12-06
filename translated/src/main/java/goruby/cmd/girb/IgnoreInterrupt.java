package goruby.cmd.girb;

import goruby.readline.Instance;
import goruby.repl.Input;
import goruby.repl.Prompt;
import java.io.IOException;
import java.io.Writer;

/** Wraps a readline instance and turns interrupts into normal lines. */
// go: cmd/girb.ignoreInterrupt
final class IgnoreInterrupt extends Writer implements Input, Prompt {
    // Embedded *readline.Instance (Go field Instance -> `instance`).
    Instance instance = null;

    // go: cmd/girb.ignoreInterrupt.Readline
    @Override
    public String readline() throws IOException {
        try {
            return instance.readline();
        } catch (Instance.InterruptException e) {
            // Ctrl-C: keep the partial line and report it as a normal line.
            return e.line;
        }
    }

    // Promoted methods of the embedded Instance (no marker, delegation).
    @Override
    public void setPrompt(String prompt) {
        instance.setPrompt(prompt);
    }

    @Override
    public void write(char[] cbuf, int off, int len) throws IOException {
        instance.write(cbuf, off, len);
    }

    @Override
    public void flush() throws IOException {
        instance.flush();
    }

    @Override
    public void close() throws IOException {
        instance.close();
    }
}
