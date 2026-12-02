package cmd.girb;

import go.github.com.goruby.readline.State;

// go: cmd/girb.rawMode
final class rawMode {
    public int stdinFd = 0;

    State state = null;

    // go: cmd/girb.rawMode.enter
    void enter() {
        throw new Error("TODO: cmd/girb.rawMode.enter");
    }

    // go: cmd/girb.rawMode.exit
    void exit() {
        throw new Error("TODO: cmd/girb.rawMode.exit");
    }
}
