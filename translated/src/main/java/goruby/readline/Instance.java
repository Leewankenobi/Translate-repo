package goruby.readline;

import goruby.repl.Input;
import goruby.repl.Prompt;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.Writer;

/** Minimal stand-in for the third-party readline instance; only what cmd/girb needs. */
public class Instance extends Writer implements Input, Prompt {
    /** Go ErrInterrupt, thrown by {@link #readline()} on Ctrl-C. */
    public static final class InterruptException extends IOException {
        public final String line;

        public InterruptException(String line) {
            super("Interrupt");
            this.line = line;
        }
    }

    private final Config config;
    private final BufferedReader in;
    private final PrintStream out;
    private String prompt = "> ";
    private boolean closed = false;

    private Instance(Config config) {
        this.config = config;
        this.in = new BufferedReader(new InputStreamReader(System.in));
        this.out = System.out;
    }

    /** Go readline.NewEx. Plain line-based console; no line editing or history. */
    public static Instance newEx(Config config) throws IOException {
        return new Instance(config == null ? new Config() : config);
    }

    /**
     * Go readline.MakeRaw. The JVM cannot switch the terminal mode without native code, so
     * this only returns a token; input stays line-buffered.
     */
    public static State makeRaw(int fd) {
        return new State();
    }

    /** Go readline.Restore. Nothing was changed by {@link #makeRaw}, so nothing to restore. */
    public static void restore(int fd, State state) {}

    @Override
    public String readline() throws IOException {
        if (closed) {
            throw new IOException("Stream closed");
        }
        if (config.funcMakeRaw != null) {
            config.funcMakeRaw.run();
        }
        try {
            out.print(prompt);
            out.flush();
            String line = in.readLine();
            if (line == null) {
                // EOF: the Go library prints the EOF prompt and returns io.EOF.
                out.print(config.eofPrompt);
                out.flush();
            }
            return line;
        } finally {
            if (config.funcExitRaw != null) {
                config.funcExitRaw.run();
            }
        }
    }

    @Override
    public void setPrompt(String prompt) {
        this.prompt = prompt == null ? "" : prompt;
    }

    @Override
    public void write(char[] cbuf, int off, int len) throws IOException {
        if (closed) {
            throw new IOException("Stream closed");
        }
        out.print(new String(cbuf, off, len));
    }

    @Override
    public void flush() throws IOException {
        out.flush();
    }

    @Override
    public void close() throws IOException {
        closed = true;
    }
}
