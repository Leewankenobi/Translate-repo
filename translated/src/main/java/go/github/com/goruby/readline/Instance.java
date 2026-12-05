package go.github.com.goruby.readline;

/** Stub of github.com/goruby/readline.Instance: only what cmd/girb needs. */
public class Instance {
    /** Stub of readline.Config: only the fields cmd/girb sets. */
    public static class Config {
        public String interruptPrompt = "";
        public String eofPrompt = "";
        public boolean historySearchFold = false;
        public Runnable funcMakeRaw = null;
        public Runnable funcExitRaw = null;
    }

    /** readline.NewEx; failure is thrown as an unchecked exception. */
    public static Instance newEx(Config config) {
        if (config == null) {
            config = new Config();
        }
        return new Instance(config);
    }

    /** readline.MakeRaw (terminal.MakeRaw): puts the terminal in raw mode, returns the old state. */
    public static State makeRaw(int fd) {
        // No portable raw-mode control from the JVM; the stand-in only records a state.
        return new State();
    }

    /** readline.Restore (terminal.Restore): restores a state saved by makeRaw. */
    public static void restore(int fd, State state) {
    }

    private final Config config;
    private final java.io.BufferedReader in;
    private final java.io.PrintStream out;
    private String prompt = "> ";
    private boolean closed = false;

    private Instance(Config config) {
        this.config = config;
        this.in = new java.io.BufferedReader(
                new java.io.InputStreamReader(System.in, java.nio.charset.StandardCharsets.UTF_8));
        this.out = System.out;
    }

    /**
     * Prints the prompt and reads one line (without the line terminator). End of input
     * is reported as an UncheckedIOException caused by an EOFException (io.EOF); a
     * failed read as an UncheckedIOException with the IOException as cause.
     */
    public String readline() {
        if (closed) {
            throw new java.io.UncheckedIOException(new java.io.IOException("Stream closed"));
        }
        out.print(prompt);
        out.flush();
        try {
            String line = in.readLine();
            if (line == null) {
                out.print(config.eofPrompt);
                out.flush();
                throw new java.io.UncheckedIOException(new java.io.EOFException());
            }
            return line;
        } catch (java.io.InterruptedIOException e) {
            out.print(config.interruptPrompt);
            out.flush();
            throw new java.io.UncheckedIOException(e);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt == null ? "" : prompt;
    }

    public void write(char[] buf, int off, int len) {
        out.print(new String(buf, off, len));
    }

    public void flush() {
        out.flush();
    }

    public void close() {
        closed = true;
        out.flush();
    }
}
