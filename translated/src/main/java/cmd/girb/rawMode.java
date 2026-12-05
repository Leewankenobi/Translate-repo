package cmd.girb;

import go.github.com.goruby.readline.Instance;
import go.github.com.goruby.readline.State;

// go: cmd/girb.rawMode
final class rawMode {
    public int stdinFd = 0;

    State state = null;

    // go: cmd/girb.rawMode.enter
    void enter() {
        // enter is used to put the terminal in raw mode
        // (sole error result: a failure of MakeRaw is thrown)
        state = Instance.makeRaw(stdinFd);
    }

    // go: cmd/girb.rawMode.exit
    void exit() {
        // exit restores the terminal's previous state
        if (state == null) {
            return;
        }

        Instance.restore(stdinFd, state);
    }
}
