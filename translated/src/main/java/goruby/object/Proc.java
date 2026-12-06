package goruby.object;

import java.util.*;

/** A user defined block of code. */
// go: object.Proc
public final class Proc implements RubyObject {
    public List<goruby.ast.FunctionParameter> parameters = new ArrayList<>();
    public goruby.ast.BlockStatement body;
    public Environment env;
    public boolean argumentCountMandatory;

    // go: object.Proc.Type
    @Override
    public Type type() {
        return new Type("");
    }

    // go: object.Proc.Inspect
    @Override
    public String inspect() {
        StringBuilder out = new StringBuilder();
        List<String> params = new ArrayList<>();
        for (goruby.ast.FunctionParameter param : parameters) {
            params.add(param.toString());
        }
        out.append("do |");
        out.append(String.join(", ", params));
        out.append("| \n");
        out.append(body.toString());
        out.append("\nend");
        return out.toString();
    }

    // go: object.Proc.Class
    @Override
    public RubyClass class_() {
        return Objects.procClass;
    }

    // go: object.Proc.Call
    public RubyObject call(CallContext context, RubyObject... args) {
        if (argumentCountMandatory && args.length != parameters.size()) {
            throw Objects.newWrongNumberOfArgumentsError(parameters.size(), args.length);
        }
        Environment extendedEnv = extendProcEnv(Arrays.asList(args));
        return context.eval(body, extendedEnv);
    }

    // go: object.Proc.extendProcEnv
    Environment extendProcEnv(List<RubyObject> args) {
        Environment env = Objects.newEnclosedEnvironment(this.env);
        List<RubyObject> arguments = new ArrayList<>(args);
        if (args.size() < parameters.size()) {
            for (int i = 0; i < parameters.size() - args.size(); i++) {
                arguments.add(Objects.NIL);
            }
        }
        for (int paramIdx = 0; paramIdx < parameters.size(); paramIdx++) {
            env.set(parameters.get(paramIdx).name.value, arguments.get(paramIdx));
        }
        return env;
    }
}
