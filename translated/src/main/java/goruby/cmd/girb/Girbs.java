package goruby.cmd.girb;

import goruby.readline.Config;
import goruby.readline.Instance;
import goruby.repl.Prompt;
import goruby.repl.PromptFunc;
import goruby.repl.Repl;
import goruby.repl.Repls;
import java.io.IOException;
import java.io.Writer;

public final class Girbs {
    private Girbs() {}

    // go: cmd/girb.noecho
    static boolean noecho = false;

    // go: cmd/girb.noprompt
    static boolean noprompt = false;

    // go: cmd/girb.main
    public static void main(String[] args) throws IOException {
        parseFlags(args);
        int exit = startRepl();
        System.exit(exit);
    }

    /**
     * Go's flag.Parse (ExitOnError) for the two bool flags. Accepts -x, --x,
     * -x=v and --x=v; the first non-flag argument or "--" ends the flags.
     */
    private static void parseFlags(String[] args) {
        for (String s : args) {
            if (s.length() < 2 || s.charAt(0) != '-') {
                return;
            }
            int numMinuses = s.charAt(1) == '-' ? 2 : 1;
            if (numMinuses == 2 && s.length() == 2) {
                return;
            }
            String name = s.substring(numMinuses);
            if (name.isEmpty() || name.charAt(0) == '-' || name.charAt(0) == '=') {
                flagFail("bad flag syntax: " + s);
            }
            String value = null;
            int eq = name.indexOf('=');
            if (eq >= 0) {
                value = name.substring(eq + 1);
                name = name.substring(0, eq);
            }
            if (!name.equals("noecho") && !name.equals("noprompt")) {
                if (name.equals("help") || name.equals("h")) {
                    usage();
                    System.exit(0);
                }
                flagFail("flag provided but not defined: -" + name);
            }
            boolean v = true;
            if (value != null) {
                v = parseBoolFlag(name, value);
            }
            if (name.equals("noecho")) {
                noecho = v;
            } else {
                noprompt = v;
            }
        }
    }

    /** Go strconv.ParseBool, failing the program like flag's ExitOnError does. */
    private static boolean parseBoolFlag(String name, String value) {
        Boolean parsed = switch (value) {
            case "1", "t", "T", "TRUE", "true", "True" -> Boolean.TRUE;
            case "0", "f", "F", "FALSE", "false", "False" -> Boolean.FALSE;
            default -> null;
        };
        if (parsed == null) {
            flagFail("invalid boolean value \"" + value + "\" for -" + name
                    + ": strconv.ParseBool: parsing \"" + value + "\": invalid syntax");
            return false;
        }
        return parsed;
    }

    private static void flagFail(String message) {
        System.err.println(message);
        usage();
        System.exit(2);
    }

    /** The flag package's default usage text (program name is "girb"). */
    private static void usage() {
        System.err.print("Usage of girb:\n"
                + "  -noecho\n    \t--noecho\n"
                + "  -noprompt\n    \t--noprompt\n");
    }

    /** Returns a readline enabled REPL's exit code. */
    // go: cmd/girb.startRepl
    static int startRepl() {
        // Configure input
        RawMode rm = new RawMode();
        // Go: int(os.Stdin.Fd()); Java has no file descriptor numbers, stdin is 0.
        rm.stdinFd = 0;
        Config config = new Config();
        config.interruptPrompt = "^C";
        config.eofPrompt = "\n";
        config.historySearchFold = true;
        config.funcMakeRaw = rm::enter;
        config.funcExitRaw = rm::exit;
        Instance l;
        try {
            l = Instance.newEx(config);
        } catch (IOException err) {
            System.err.printf("Error initializing readlines: %s%n", err.getMessage());
            return 1;
        }
        try {
            IgnoreInterrupt lNoInterrupt = new IgnoreInterrupt();
            lNoInterrupt.instance = l;

            Writer out = lNoInterrupt;
            if (noecho) {
                out = Writer.nullWriter();
            }
            Prompt prompt = lNoInterrupt;
            if (noprompt) {
                prompt = new PromptFunc(Girbs::discardPrompt);
            }

            Repl r = Repls.new_(lNoInterrupt, out, prompt);
            try {
                r.start();
            } catch (IOException err) {
                System.err.printf("Error within repl: %s%n", err.getMessage());
                return 1;
            }

            return 0;
        } finally {
            // defer l.Close(): Go discards its error.
            try {
                l.close();
            } catch (IOException ignored) {
                // discarded, as in Go
            }
        }
    }

    // go: cmd/girb.discardPrompt
    static void discardPrompt(String prompt) {
    }
}
