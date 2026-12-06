package goruby.main;

import goruby.interpreter.Interpreter;
import goruby.interpreter.Interpreters;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;

public final class Mains {
    private Mains() {}

    // go: ..onelineScripts
    static final MultiString onelineScripts = new MultiString();

    // go: ..main
    public static void main(String[] args) throws java.io.IOException {
        int first = parseFlags(args);
        Interpreter interpreter = Interpreters.new_();
        if (!onelineScripts.isEmpty()) {
            String input = String.join("\n", onelineScripts);
            try {
                interpreter.interpret("", input);
            } catch (Exception err) {
                exitWithCause(err);
            }
            return;
        }
        String[] rest = Arrays.copyOfRange(args, first, args.length);
        if (rest.length == 0) {
            logLine("No program files specified");
            System.exit(1);
            return;
        }
        byte[] fileBytes;
        try {
            fileBytes = Files.readAllBytes(Path.of(rest[0]));
        } catch (IOException err) {
            logLine("Error while opening program file: *fs.PathError:" + pathErrorText(rest[0], err));
            System.exit(1);
            return;
        }
        try {
            interpreter.interpret(rest[0], fileBytes);
        } catch (Exception err) {
            exitWithCause(err);
        }
    }

    // Parses the flags the way Go's flag package does (ExitOnError). Returns the index of the first
    // non-flag argument.
    private static int parseFlags(String[] args) {
        int i = 0;
        while (i < args.length) {
            String a = args[i];
            if (a.length() < 2 || a.charAt(0) != '-') {
                break;
            }
            if (a.equals("--")) {
                i++;
                break;
            }
            String name = a.substring(a.startsWith("--") ? 2 : 1);
            String value = null;
            int eq = name.indexOf('=');
            if (eq >= 0) {
                value = name.substring(eq + 1);
                name = name.substring(0, eq);
            }
            if (name.equals("e")) {
                if (value == null) {
                    if (i + 1 >= args.length) {
                        flagError("flag needs an argument: -e");
                        return i;
                    }
                    value = args[++i];
                }
                onelineScripts.set(value);
            } else if (name.equals("h") || name.equals("help")) {
                usage();
                System.exit(0);
                return i;
            } else {
                flagError("flag provided but not defined: -" + name);
                return i;
            }
            i++;
        }
        return i;
    }

    private static void usage() {
        System.err.print("Usage of goruby:\n  -e value\n    \tone line of script. Several -e's allowed. Omit [programfile]\n");
    }

    private static void flagError(String msg) {
        System.err.print(msg + "\n");
        usage();
        System.exit(2);
    }

    // Prints the root cause's message (errors.Cause) and exits with status 1.
    private static void exitWithCause(Exception err) {
        Throwable cause = err;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        System.out.print(cause.getMessage() + "\n");
        System.exit(1);
    }

    // Go's log package: timestamp prefix, then the message on stderr.
    private static void logLine(String msg) {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss"));
        System.err.print(stamp + " " + msg + "\n");
    }

    // The text of the Go *fs.PathError that os.ReadFile returns.
    private static String pathErrorText(String path, IOException err) {
        if (err instanceof NoSuchFileException) {
            return "open " + path + ": no such file or directory";
        }
        if (err instanceof AccessDeniedException) {
            return "open " + path + ": permission denied";
        }
        if (Files.isDirectory(Path.of(path))) {
            return "read " + path + ": is a directory";
        }
        return "open " + path + ": " + err.getMessage();
    }
}
