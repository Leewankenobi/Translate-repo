package object;

import java.util.List;
import java.util.Map;

/** A Function represents a user defined function. It is no real Ruby object. */
// go: object.Function
public final class Function implements RubyMethod {
    public List<FunctionParameter> parameters;
    public ast.BlockStatement body;
    public Environment env;
    public int methodVisibility;

    // go: object.Function.String
    public String string() {
        List<String> params = new java.util.ArrayList<>();
        for (FunctionParameter p : parameters) {
            params.add(p.string());
        }
        return "fn(" + String.join(", ", params) + ") {\n" + body.string() + "\n}";
    }

    // go: object.Function.Call
    public RubyObject call(CallContext context, RubyObject... args) {
        extractBlockFromArgsResult extracted = ObjectPackage.extractBlockFromArgs(java.util.Arrays.asList(args));
        Proc block = extracted.v0();
        List<RubyObject> arguments = extracted.v1();
        functionParameters declared = new functionParameters();
        // a nil slice in Go behaves like an empty one
        if (parameters == null) {
            parameters = new java.util.ArrayList<>();
        }
        declared.addAll(parameters);
        int defaultParams = declared.defaultParamCount();
        if (arguments.size() < parameters.size() - defaultParams || arguments.size() > parameters.size()) {
            throw ObjectPackage.newWrongNumberOfArgumentsError(parameters.size(), arguments.size());
        }
        Map<String, RubyObject> params = populateParameters(arguments);
        RubyObject contextSelf = context.env().get("self").orElse(null);
        Self contextSelfObject = (Self) contextSelf;
        Environment extendedEnv = extendFunctionEnv(contextSelfObject, params, block);
        RubyObject evaluated = context.eval(body, extendedEnv);
        return unwrapReturnValue(evaluated);
    }

    // go: object.Function.Visibility
    public int visibility() {
        return methodVisibility;
    }

    // go: object.Function.populateParameters
    Map<String, RubyObject> populateParameters(List<RubyObject> args) {
        if (parameters == null) {
            parameters = new java.util.ArrayList<>();
        }
        if (args.size() > parameters.size()) {
            throw ObjectPackage.newWrongNumberOfArgumentsError(parameters.size(), args.size());
        }
        Map<String, RubyObject> params = new java.util.HashMap<>();

        functionParameters declared = new functionParameters();
        declared.addAll(parameters);
        separateDefaultParamsResult separated = declared.separateDefaultParams();
        List<FunctionParameter> mandatory = separated.v0();
        List<FunctionParameter> defaults = separated.v1();

        if (args.size() < mandatory.size() - defaults.size() || args.size() > parameters.size()) {
            throw ObjectPackage.newWrongNumberOfArgumentsError(parameters.size(), args.size());
        }

        if (args.size() == parameters.size()) {
            for (int paramIdx = 0; paramIdx < parameters.size(); paramIdx++) {
                params.put(parameters.get(paramIdx).name, args.get(paramIdx));
            }
            return params;
        }

        List<FunctionParameter> ordered = new java.util.ArrayList<>(mandatory);
        ordered.addAll(defaults);

        for (int paramIdx = 0; paramIdx < ordered.size(); paramIdx++) {
            FunctionParameter param = ordered.get(paramIdx);
            if (paramIdx >= args.size()) {
                params.put(param.name, param.default_);
                continue;
            }
            params.put(param.name, args.get(paramIdx));
        }
        return params;
    }

    // go: object.Function.extendFunctionEnv
    Environment extendFunctionEnv(Self context, Map<String, RubyObject> params, Proc block) {
        // encapsulate the block within a new self, but with the same object
        Self funcSelf = new Self();
        funcSelf.rubyObject = context.rubyObject;
        funcSelf.name = context.name;
        funcSelf.block = block;
        Environment env = ObjectPackage.newEnclosedEnvironment(this.env);
        env.set("self", funcSelf);
        for (Map.Entry<String, RubyObject> e : params.entrySet()) {
            env.set(e.getKey(), e.getValue());
        }
        return env;
    }

    // go: object.Function.unwrapReturnValue
    RubyObject unwrapReturnValue(RubyObject obj) {
        if (obj instanceof ReturnValue returnValue) {
            return returnValue.value;
        }
        return obj;
    }

    /** Go prints values through their String method. */
    @Override
    public String toString() {
        return string();
    }
}
