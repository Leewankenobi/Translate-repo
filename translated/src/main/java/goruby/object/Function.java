package goruby.object;

import java.util.*;

/** A user defined function. It is no real Ruby object. */
// go: object.Function
public final class Function implements RubyMethod {
    public List<FunctionParameter> parameters = new ArrayList<>();
    public goruby.ast.BlockStatement body;
    public Environment env;
    public MethodVisibility methodVisibility = MethodVisibility.PUBLIC_METHOD;

    // go: object.Function.String
    @Override
    public String toString() {
        List<String> params = new ArrayList<>();
        for (FunctionParameter p : parameters) {
            params.add(p.toString());
        }
        return "fn(" + String.join(", ", params) + ") {\n" + body.toString() + "\n}";
    }

    // go: object.Function.Call
    @Override
    public RubyObject call(CallContext context, RubyObject... args) {
        Objects.ExtractBlockFromArgsResult extracted = Objects.extractBlockFromArgs(Arrays.asList(args));
        Proc block = extracted.block();
        List<RubyObject> arguments = extracted.args();
        FunctionParameters funcParams = new FunctionParameters();
        funcParams.addAll(parameters);
        int defaultParams = funcParams.defaultParamCount();
        if (arguments.size() < parameters.size() - defaultParams || arguments.size() > parameters.size()) {
            throw Objects.newWrongNumberOfArgumentsError(parameters.size(), arguments.size());
        }
        Map<String, RubyObject> params = populateParameters(arguments);
        RubyObject contextSelf = context.env().get("self").orElse(null);
        Self contextSelfObject = (Self) contextSelf;
        Environment extendedEnv = extendFunctionEnv(contextSelfObject, params, block);
        RubyObject evaluated = context.eval(body, extendedEnv);
        return unwrapReturnValue(evaluated);
    }

    // go: object.Function.Visibility
    @Override
    public MethodVisibility visibility() {
        return methodVisibility;
    }

    // go: object.Function.populateParameters
    Map<String, RubyObject> populateParameters(List<RubyObject> args) {
        if (args.size() > parameters.size()) {
            throw Objects.newWrongNumberOfArgumentsError(parameters.size(), args.size());
        }
        Map<String, RubyObject> params = new LinkedHashMap<>();

        FunctionParameters funcParams = new FunctionParameters();
        funcParams.addAll(parameters);
        Map.Entry<List<FunctionParameter>, List<FunctionParameter>> separated = funcParams.separateDefaultParams();
        List<FunctionParameter> mandatory = separated.getKey();
        List<FunctionParameter> defaults = separated.getValue();

        if (args.size() < mandatory.size() - defaults.size() || args.size() > parameters.size()) {
            throw Objects.newWrongNumberOfArgumentsError(parameters.size(), args.size());
        }

        if (args.size() == parameters.size()) {
            for (int paramIdx = 0; paramIdx < parameters.size(); paramIdx++) {
                params.put(parameters.get(paramIdx).name, args.get(paramIdx));
            }
            return params;
        }

        List<FunctionParameter> ordered = new ArrayList<>(mandatory);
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
        Environment newEnv = Objects.newEnclosedEnvironment(env);
        newEnv.set("self", funcSelf);
        for (Map.Entry<String, RubyObject> e : params.entrySet()) {
            newEnv.set(e.getKey(), e.getValue());
        }
        return newEnv;
    }

    // go: object.Function.unwrapReturnValue
    RubyObject unwrapReturnValue(RubyObject obj) {
        if (obj instanceof ReturnValue returnValue) {
            return returnValue.value;
        }
        return obj;
    }
}
