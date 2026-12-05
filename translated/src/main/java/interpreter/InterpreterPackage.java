package interpreter;

import java.io.IOError;
import java.nio.file.Path;
import java.util.ArrayList;

public final class InterpreterPackage {
    private InterpreterPackage() {}

    // go: interpreter.New
    public static Interpreter new_() {
        String cwd;
        try {
            cwd = Path.of("").toAbsolutePath().toString();
        } catch (IOError err) {
            cwd = "";
            System.err.printf("Cannot get working directory: %s%n", err);
        }
        object.Environment env = object.ObjectPackage.newMainEnvironment();
        object.Array loadPathArr = (object.Array) env.get("$:").orElse(null);
        if (loadPathArr.elements == null) {
            loadPathArr.elements = new ArrayList<>();
        }
        object.String_ cwdString = new object.String_();
        cwdString.value = cwd;
        loadPathArr.elements.add(cwdString);
        env.setGlobal("$:", loadPathArr);
        interpreter_ i = new interpreter_();
        i.environment = env;
        return i;
    }
}
