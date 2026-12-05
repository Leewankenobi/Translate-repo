package object;

import java.util.List;

// go: object.Proc
public final class Proc implements RubyObject {
    public List<ast.FunctionParameter> parameters;
    public ast.BlockStatement body;
    public Environment env;
    public boolean argumentCountMandatory;

    // go: object.Proc.Type
    public String type() {
        return "";
    }

    // go: object.Proc.Inspect
    public String inspect() {
        List<String> params = new java.util.ArrayList<>();
        for (ast.FunctionParameter p : parameters) {
            params.add(p.string());
        }
        return "do |" + String.join(", ", params) + "| \n" + body.string() + "\nend";
    }

    // go: object.Proc.Class
    public RubyClass class_() {
        return ObjectPackage.procClass;
    }

    // go: object.Proc.Call
    public RubyObject call(CallContext context, RubyObject... args) {
        if (argumentCountMandatory && args.length != parameters.size()) {
            throw ObjectPackage.newWrongNumberOfArgumentsError(parameters.size(), args.length);
        }
        Environment extendedEnv = extendProcEnv(java.util.Arrays.asList(args));
        return context.eval(body, extendedEnv);
    }

    // go: object.Proc.extendProcEnv
    Environment extendProcEnv(List<RubyObject> args) {
        Environment env = ObjectPackage.newEnclosedEnvironment(this.env);
        List<RubyObject> arguments = new java.util.ArrayList<>(args);
        if (args.size() < parameters.size()) {
            for (int i = 0; i < (parameters.size() - args.size()); i++) {
                arguments.add(ObjectPackage.NIL);
            }
        }
        for (int paramIdx = 0; paramIdx < parameters.size(); paramIdx++) {
            env.set(parameters.get(paramIdx).name.value, arguments.get(paramIdx));
        }
        return env;
    }
}
