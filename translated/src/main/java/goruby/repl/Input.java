package goruby.repl;

import java.io.IOException;

/** Defines the input interface for the repl. */
// go: repl.Input
public interface Input {
    /** Returns the next line of input, or {@code null} at end of input (Go io.EOF); the repl then exits. */
    String readline() throws IOException;
}
