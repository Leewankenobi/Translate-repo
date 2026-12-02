package cmd.girb;

public final class GirbPackage {
    private GirbPackage() {}

    // go: cmd/girb.noecho
    static boolean noecho = false;

    // go: cmd/girb.noprompt
    static boolean noprompt = false;

    // go: cmd/girb.main
    public static void main(String[] args) {
        throw new Error("TODO: cmd/girb.main");
    }

    // go: cmd/girb.startRepl
    static int startRepl() {
        throw new Error("TODO: cmd/girb.startRepl");
    }

    // go: cmd/girb.discardPrompt
    static void discardPrompt(String ignored) {
        throw new Error("TODO: cmd/girb.discardPrompt");
    }
}
