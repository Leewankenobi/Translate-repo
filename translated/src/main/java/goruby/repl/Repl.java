package goruby.repl;

import java.io.IOException;

/** Defines the interface to the Repl. */
// go: repl.Repl
public interface Repl {
    /** Starts the repl. If an error occurs, e.g. from Input, it is thrown. */
    void start() throws IOException;
}
