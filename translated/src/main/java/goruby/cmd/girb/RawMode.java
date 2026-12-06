package goruby.cmd.girb;

import goruby.readline.Instance;
import goruby.readline.State;

/** Helper for entering and exiting raw mode. */
// go: cmd/girb.rawMode
final class RawMode {
    // Go field StdinFd (exported field of an unexported type, kept public).
    public int stdinFd = 0;

    State state = null;

    /** Puts the terminal in raw mode. */
    // go: cmd/girb.rawMode.enter
    void enter() {
        state = Instance.makeRaw(stdinFd);
    }

    /** Restores the terminal's previous state. */
    // go: cmd/girb.rawMode.exit
    void exit() {
        if (state == null) {
            return;
        }

        Instance.restore(stdinFd, state);
    }
}
