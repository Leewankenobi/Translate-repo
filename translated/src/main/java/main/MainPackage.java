package main;

import interpreter.Interpreter;
import interpreter.InterpreterPackage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;

public final class MainPackage {
    private MainPackage() {}

    // go: ..onelineScripts
    static multiString onelineScripts = new multiString();

    // go: ..main
    public static void main(String[] args) {
        // flag.Parse: only -e is defined; flags stop at the first non-flag or "--".
        int next = 0;
        while (next < args.length) {
            String s = args[next];
            if (s.length() < 2 || s.charAt(0) != '-') {
                break;
            }
            int numMinuses = 1;
            if (s.charAt(1) == '-') {
                numMinuses++;
                if (s.length() == 2) {
                    next++;
                    break;
                }
            }
            String name = s.substring(numMinuses);
            if (name.isEmpty() || name.charAt(0) == '-' || name.charAt(0) == '=') {
                System.err.print("bad flag syntax: " + s + "\n");
                usage();
                System.exit(2);
            }
            next++;
            String value = null;
            int eq = name.indexOf('=');
            if (eq >= 0) {
                value = name.substring(eq + 1);
                name = name.substring(0, eq);
            }
            if (name.equals("h") || name.equals("help")) {
                usage();
                System.exit(0);
            }
            if (!name.equals("e")) {
                System.err.print("flag provided but not defined: -" + name + "\n");
                usage();
                System.exit(2);
            }
            if (value == null) {
                if (next >= args.length) {
                    System.err.print("flag needs an argument: -" + name + "\n");
                    usage();
                    System.exit(2);
                }
                value = args[next];
                next++;
            }
            onelineScripts.set(value);
        }

        Interpreter interpreter = InterpreterPackage.new_();
        if (onelineScripts.size() != 0) {
            String input = String.join("\n", onelineScripts);
            try {
                interpreter.interpret("", input);
            } catch (RuntimeException err) {
                System.out.print(cause(err) + "\n");
                System.exit(1);
            }
            return;
        }
        String[] rest = Arrays.copyOfRange(args, next, args.length);
        if (rest.length == 0) {
            logln("No program files specified");
            System.exit(1);
        }
        byte[] fileBytes;
        try {
            fileBytes = Files.readAllBytes(Path.of(rest[0]));
        } catch (IOException err) {
            logln("Error while opening program file: " + err.getClass().getSimpleName() + ":" + err.getMessage());
            System.exit(1);
            return;
        }
        try {
            interpreter.interpret(rest[0], fileBytes);
        } catch (RuntimeException err) {
            System.out.print(cause(err) + "\n");
            System.exit(1);
        }
    }

    // errors.Cause: the innermost cause, or the error itself when it has none.
    private static Throwable cause(Throwable err) {
        Throwable c = err;
        while (c.getCause() != null) {
            c = c.getCause();
        }
        return c;
    }

    // log.Println: timestamp prefix on stderr.
    private static void logln(String msg) {
        String stamp = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss").format(LocalDateTime.now());
        System.err.print(stamp + " " + msg + "\n");
    }

    // flag package usage text for the only flag, -e.
    private static void usage() {
        System.err.print("Usage of goruby:\n"
                + "  -e string\n"
                + "    \tone line of script. Several -e's allowed. Omit [programfile]\n");
    }
}
