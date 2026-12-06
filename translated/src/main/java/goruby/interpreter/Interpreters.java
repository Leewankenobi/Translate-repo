package goruby.interpreter;

import goruby.object.Array;
import goruby.object.Environment;
import goruby.object.Objects;
import goruby.object.String_;

public final class Interpreters {
    private Interpreters() {}

    /** Returns an Interpreter ready to use, with the environment set to a main environment. */
    // go: interpreter.New
    public static Interpreter new_() {
        // os.Getwd: user.dir is always available in Java, so no error branch is needed.
        String cwd = System.getProperty("user.dir");
        Environment env = Objects.newMainEnvironment();
        Array loadPathArr = (Array) env.get("$:").orElse(null);
        String_ dir = new String_();
        dir.value = cwd;
        loadPathArr.elements.add(dir);
        env.setGlobal("$:", loadPathArr);
        Interpreter_ interpreter = new Interpreter_();
        interpreter.environment = env;
        return interpreter;
    }
}
