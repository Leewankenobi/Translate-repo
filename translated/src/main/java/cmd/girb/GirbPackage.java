package cmd.girb;

import go.github.com.goruby.readline.Instance;
import repl.Prompt;
import repl.PromptFunc;
import repl.Repl;
import repl.ReplPackage;

public final class GirbPackage {
    private GirbPackage() {}

    // go: cmd/girb.noecho
    static boolean noecho = false;

    // go: cmd/girb.noprompt
    static boolean noprompt = false;

    // go: cmd/girb.main
    public static void main(String[] args) {
        parseFlags(args);
        System.exit(startRepl());
    }

    // flag.Parse (ExitOnError): stops at the first non-flag argument or "--".
    // Usage text is not reproduced; the error line is printed and the exit code is 2.
    private static void parseFlags(String[] args) {
        int i = 0;
        while (i < args.length) {
            String s = args[i];
            if (s.length() < 2 || s.charAt(0) != '-') {
                break;
            }
            int numMinuses = 1;
            if (s.charAt(1) == '-') {
                numMinuses++;
                if (s.length() == 2) {
                    i++;
                    break;
                }
            }
            String name = s.substring(numMinuses);
            if (name.isEmpty() || name.charAt(0) == '-' || name.charAt(0) == '=') {
                flagFail("bad flag syntax: " + s);
            }
            i++;
            String value = null;
            int eq = name.indexOf('=');
            if (eq >= 0) {
                value = name.substring(eq + 1);
                name = name.substring(0, eq);
            }
            boolean set;
            switch (name) {
                case "noecho", "noprompt" -> {
                    if (value == null) {
                        set = true;
                    } else {
                        Boolean parsed = parseBool(value);
                        if (parsed == null) {
                            flagFail("invalid boolean value " + quote(value) + " for -" + name);
                        }
                        set = parsed;
                    }
                    if (name.equals("noecho")) {
                        noecho = set;
                    } else {
                        noprompt = set;
                    }
                }
                default -> flagFail("flag provided but not defined: -" + name);
            }
        }
    }

    private static void flagFail(String message) {
        System.err.println(message);
        System.exit(2);
    }

    // strconv.ParseBool; null when the text is not a boolean.
    private static Boolean parseBool(String str) {
        return switch (str) {
            case "1", "t", "T", "TRUE", "true", "True" -> Boolean.TRUE;
            case "0", "f", "F", "FALSE", "false", "False" -> Boolean.FALSE;
            default -> null;
        };
    }

    private static String quote(String s) {
        return "\"" + s + "\"";
    }

    // go: cmd/girb.startRepl
    static int startRepl() {
        // Configure input
        rawMode rm = new rawMode();
        rm.stdinFd = 0; // os.Stdin.Fd()
        Instance.Config config = new Instance.Config();
        config.interruptPrompt = "^C";
        config.eofPrompt = "\n";
        config.historySearchFold = true;
        config.funcMakeRaw = rm::enter;
        config.funcExitRaw = rm::exit;
        Instance l;
        try {
            l = Instance.newEx(config);
        } catch (RuntimeException err) {
            System.err.printf("Error initializing readlines: %s%n", err);
            return 1;
        }
        try {
            ignoreInterrupt lNoInterrupt = new ignoreInterrupt();
            lNoInterrupt.instance = l;

            java.io.Writer out = lNoInterrupt;
            if (noecho) {
                out = java.io.Writer.nullWriter();
            }
            Prompt prompt = lNoInterrupt;
            if (noprompt) {
                prompt = new PromptFunc(GirbPackage::discardPrompt);
            }

            Repl r = ReplPackage.new_(lNoInterrupt, out, prompt);
            try {
                r.start();
            } catch (RuntimeException err) {
                System.err.printf("Error within repl: %s%n", err);
                return 1;
            }

            return 0;
        } finally {
            l.close();
        }
    }

    // go: cmd/girb.discardPrompt
    static void discardPrompt(String ignored) {
    }
}
