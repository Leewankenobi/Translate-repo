package cmd.girb;

import go.github.com.goruby.readline.Instance;

// go: cmd/girb.ignoreInterrupt
final class ignoreInterrupt extends java.io.Writer implements repl.Input, repl.Prompt {
    // embedded *readline.Instance
    public Instance instance;

    // go: cmd/girb.ignoreInterrupt.Readline
    @Override
    public String readline() {
        throw new Error("TODO: cmd/girb.ignoreInterrupt.Readline");
    }

    // promoted from the embedded Instance
    @Override
    public void setPrompt(String prompt) { instance.setPrompt(prompt); }

    @Override
    public void write(char[] buf, int off, int len) { instance.write(buf, off, len); }

    @Override
    public void flush() { instance.flush(); }

    @Override
    public void close() { instance.close(); }
}
