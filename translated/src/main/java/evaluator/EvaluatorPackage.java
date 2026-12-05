package evaluator;

import java.util.ArrayList;
import java.util.List;

import object.ObjectPackage;

/** Package-level declarations of Go package evaluator. */
public final class EvaluatorPackage {
    private EvaluatorPackage() {}

    // go: evaluator.wrapStack
    static Throwable wrapStack(Throwable err, ast.Node node, ast.Node root, go.token.File file) {
        stackError e = new stackError();
        e.underlyingError = err;
        e.node = node;
        e.root = root;
        e.file = file;
        return e;
    }

    // go: evaluator.expandToArrayIfNeeded
    static object.RubyObject expandToArrayIfNeeded(object.RubyObject obj) {
        if (!(obj instanceof rubyObjects arr)) {
            return obj;
        }
        return ObjectPackage.newArray(arr.toArray(new object.RubyObject[0]));
    }

    // go: evaluator.Eval
    public static object.RubyObject eval(ast.Node node, object.Environment env) {
        switch (node) {
        case null -> {
            return null;
        }

        // Statements
        case ast.Program n -> {
            return evalProgram(n.statements, env);
        }
        case ast.ExpressionStatement n -> {
            return eval(n.expression, env);
        }
        case ast.ReturnStatement n -> {
            object.RubyObject val;
            try {
                val = eval(n.returnValue, env);
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval of return statement");
            }
            object.ReturnValue rv = new object.ReturnValue();
            rv.value = val;
            return rv;
        }
        case ast.BlockStatement n -> {
            return evalBlockStatement(n, env);
        }

        // Literals
        case ast.IntegerLiteral n -> {
            return ObjectPackage.newInteger(n.value);
        }
        case ast.Boolean_ n -> {
            return nativeBoolToBooleanObject(n.value);
        }
        case ast.Nil n -> {
            return ObjectPackage.NIL;
        }
        case ast.Self n -> {
            return env.get("self").orElse(null);
        }
        case ast.Keyword__FILE__ n -> {
            object.String_ s = new object.String_();
            s.value = n.filename;
            return s;
        }
        case ast.InstanceVariable n -> {
            object.Self selfObj = (object.Self) env.get("self").orElse(null);
            if (!(selfObj.rubyObject instanceof object.Environment selfAsEnv)) {
                throw evalWithStack(ObjectPackage.newSyntaxError(
                        new RuntimeException("instance variable not allowed for " + selfObj.name)));
            }
            return selfAsEnv.get(n.string()).orElse(ObjectPackage.NIL);
        }
        case ast.Identifier n -> {
            return evalIdentifier(n, env);
        }
        case ast.Global n -> {
            return env.get(n.value).orElse(ObjectPackage.NIL);
        }
        case ast.StringLiteral n -> {
            object.String_ s = new object.String_();
            s.value = n.value;
            return s;
        }
        case ast.SymbolLiteral n -> {
            switch (n.value) {
            case ast.Identifier value -> {
                object.Symbol sym = new object.Symbol();
                sym.value = value.value;
                return sym;
            }
            case ast.StringLiteral value -> {
                object.RubyObject str;
                try {
                    str = eval(value, env);
                } catch (RuntimeException err) {
                    throw evalWrap(err, "eval symbol literal string");
                }
                if (str instanceof object.String_ s) {
                    object.Symbol sym = new object.Symbol();
                    sym.value = s.value;
                    return sym;
                }
                throw evalWithStack(new RuntimeException(
                        "error while parsing SymbolLiteral: expected *object.String, got " + goType(str, "object")));
            }
            case null, default -> {
                throw evalWithStack(ObjectPackage.newSyntaxError(
                        new RuntimeException("malformed symbol AST: " + goType(n.value, "ast"))));
            }
            }
        }
        case ast.FunctionLiteral n -> {
            object.RubyObject context = env.get("self").orElse(null);
            boolean inClassOrModule = ((object.Self) context).rubyObject instanceof object.Environment;
            if (n.receiver != null) {
                object.RubyObject rec;
                try {
                    rec = eval(n.receiver, env);
                } catch (RuntimeException err) {
                    throw evalWrap(err, "eval function receiver");
                }
                context = rec;
                boolean recIsEnv = context instanceof object.Environment;
                if (recIsEnv || inClassOrModule) {
                    inClassOrModule = true;
                    context = (object.RubyClassObject) context.class_();
                }
            }
            List<object.FunctionParameter> params = new ArrayList<>();
            if (n.parameters != null) {
                for (ast.FunctionParameter param : n.parameters) {
                    object.RubyObject def;
                    try {
                        def = eval(param.default_, env);
                    } catch (RuntimeException err) {
                        throw evalWrap(err, "eval function literal param");
                    }
                    object.FunctionParameter p = new object.FunctionParameter();
                    p.name = param.name.value;
                    p.default_ = def;
                    params.add(p);
                }
            }
            object.Function function = new object.Function();
            function.parameters = params;
            function.env = env;
            function.body = n.body;
            object.RubyObject extended = ObjectPackage.addMethod(context, n.name.value, function);
            if (n.receiver != null && !inClassOrModule) {
                object.EnvEntryInfo envInfo = ObjectPackage.envStat(env, context).orElse(null);
                envInfo.env().set(n.receiver.value, extended);
            }
            object.Symbol sym = new object.Symbol();
            sym.value = n.name.value;
            return sym;
        }
        case ast.BlockExpression n -> {
            object.Proc block = new object.Proc();
            block.parameters = n.parameters;
            block.body = n.body;
            block.env = env;
            return block;
        }
        case ast.ArrayLiteral n -> {
            List<object.RubyObject> elements;
            try {
                elements = evalExpressions(n.elements, env);
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval array literal");
            }
            object.Array arr = new object.Array();
            arr.elements = elements;
            return arr;
        }
        case ast.HashLiteral n -> {
            object.Hash hash = new object.Hash();
            if (n.map != null) {
                for (java.util.Map.Entry<ast.Expression, ast.Expression> entry : n.map.entrySet()) {
                    object.RubyObject key;
                    try {
                        key = eval(entry.getKey(), env);
                    } catch (RuntimeException err) {
                        throw evalWrap(err, "eval hash key");
                    }
                    object.RubyObject value;
                    try {
                        value = eval(entry.getValue(), env);
                    } catch (RuntimeException err) {
                        throw evalWrap(err, "eval hash value");
                    }
                    hash.set(key, value);
                }
            }
            return hash;
        }
        case ast.ExpressionList n -> {
            rubyObjects objects = new rubyObjects();
            for (ast.Expression e : n) {
                object.RubyObject obj;
                try {
                    obj = eval(e, env);
                } catch (RuntimeException err) {
                    throw evalWrap(err, "eval expression list");
                }
                objects.add(obj);
            }
            return objects;
        }

        // Expressions
        case ast.Assignment n -> {
            object.RubyObject right;
            try {
                right = eval(n.right, env);
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval right hand Assignment side");
            }

            switch (n.left) {
            case ast.IndexExpression left -> {
                object.RubyObject indexLeft;
                try {
                    indexLeft = eval(left.left, env);
                } catch (RuntimeException err) {
                    throw evalWrap(err,
                            "eval left hand Assignment side: eval left side of IndexExpression");
                }
                object.RubyObject index;
                try {
                    index = eval(left.index, env);
                } catch (RuntimeException err) {
                    throw evalWrap(err,
                            "eval left hand Assignment side: eval right side of IndexExpression");
                }
                return evalIndexExpressionAssignment(indexLeft, index, expandToArrayIfNeeded(right));
            }
            case ast.InstanceVariable left -> {
                object.Self selfObj = (object.Self) env.get("self").orElse(null);
                if (!(selfObj.rubyObject instanceof object.Environment selfAsEnv)) {
                    throw evalWrap(ObjectPackage.newSyntaxError(
                            new RuntimeException("instance variable not allowed for " + selfObj.name)),
                            "eval left hand Assignment side");
                }
                right = expandToArrayIfNeeded(right);
                selfAsEnv.set(left.string(), right);
                return right;
            }
            case ast.Identifier left -> {
                right = expandToArrayIfNeeded(right);
                env.set(left.value, right);
                return right;
            }
            case ast.Global left -> {
                right = expandToArrayIfNeeded(right);
                env.setGlobal(left.value, right);
                return right;
            }
            case ast.ExpressionList left -> {
                List<object.RubyObject> values = new ArrayList<>();
                if (right instanceof rubyObjects list) {
                    values.addAll(list);
                } else {
                    values.add(right);
                }
                if (left.size() > values.size()) {
                    // enlarge slice
                    while (values.size() <= left.size()) {
                        values.add(ObjectPackage.NIL);
                    }
                }
                for (int i = 0; i < left.size(); i++) {
                    ast.Expression exp = left.get(i);
                    if (exp instanceof ast.InstanceVariable) {
                        object.Self selfObj = (object.Self) env.get("self").orElse(null);
                        if (!(selfObj.rubyObject instanceof object.Environment selfAsEnv)) {
                            throw evalWrap(ObjectPackage.newSyntaxError(
                                    new RuntimeException("instance variable not allowed for " + selfObj.name)),
                                    "eval left hand Assignment side");
                        }
                        selfAsEnv.set(exp.string(), values.get(i));
                        continue;
                    }
                    if (exp instanceof ast.IndexExpression indexExp) {
                        object.RubyObject indexLeft;
                        try {
                            indexLeft = eval(indexExp.left, env);
                        } catch (RuntimeException err) {
                            throw evalWrap(err,
                                    "eval left hand Assignment side: eval left side of IndexExpression");
                        }
                        object.RubyObject index;
                        try {
                            index = eval(indexExp.index, env);
                        } catch (RuntimeException err) {
                            throw evalWrap(err,
                                    "eval left hand Assignment side: eval right side of IndexExpression");
                        }
                        evalIndexExpressionAssignment(indexLeft, index, values.get(i));
                        continue;
                    }
                    env.set(exp.string(), values.get(i));
                }
                return expandToArrayIfNeeded(right);
            }
            case null, default -> {
                throw evalWithStack(ObjectPackage.newSyntaxError(
                        new RuntimeException("Assignment not supported to " + goType(n.left, "ast"))));
            }
            }
        }
        case ast.ModuleExpression n -> {
            object.RubyObject module = env.get(n.name.value).orElse(null);
            if (module == null) {
                module = ObjectPackage.newModule(n.name.value, env);
            }
            object.Environment moduleEnv = (object.Environment) module;
            object.Self newSelf = new object.Self();
            newSelf.rubyObject = module;
            newSelf.name = n.name.value;
            moduleEnv.set("self", newSelf);
            object.RubyObject bodyReturn;
            try {
                bodyReturn = eval(n.body, moduleEnv);
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval Module body");
            }
            object.Self self = (object.Self) moduleEnv.get("self").orElse(null);
            env.set(n.name.value, self.rubyObject);
            return bodyReturn;
        }
        case ast.ClassExpression n -> {
            String superClassName = "Object";
            if (n.superClass != null) {
                superClassName = n.superClass.value;
            }
            object.RubyObject superClass = env.get(superClassName).orElse(null);
            if (superClass == null) {
                throw evalWrap(ObjectPackage.newUninitializedConstantNameError(superClassName),
                        "eval class superclass");
            }
            object.RubyObject class_ = env.get(n.name.value).orElse(null);
            if (class_ == null) {
                class_ = ObjectPackage.newClass(n.name.value, (object.RubyClassObject) superClass, env);
            }
            object.Environment classEnv = (object.Environment) class_;
            object.Self newSelf = new object.Self();
            newSelf.rubyObject = class_;
            newSelf.name = n.name.value;
            classEnv.set("self", newSelf);
            object.RubyObject bodyReturn;
            try {
                bodyReturn = eval(n.body, classEnv);
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval class body");
            }
            object.Self self = (object.Self) classEnv.get("self").orElse(null);
            env.set(n.name.value, self.rubyObject);
            return bodyReturn;
        }
        case ast.ContextCallExpression n -> {
            object.RubyObject context;
            try {
                context = eval(n.context, env);
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval method call receiver");
            }
            if (context == null) {
                context = env.get("self").orElse(null);
            }
            List<object.RubyObject> args;
            try {
                args = new ArrayList<>(orEmpty(evalExpressions(n.arguments, env)));
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval method call arguments");
            }
            if (n.block != null) {
                object.RubyObject block;
                try {
                    block = eval(n.block, env);
                } catch (RuntimeException err) {
                    throw evalWrap(err, "eval method call block");
                }
                args.add(block);
            }
            callContext ctx = new callContext();
            ctx.callContext = ObjectPackage.newCallContext(env, context);
            return ObjectPackage.send(ctx, n.function.value, args.toArray(new object.RubyObject[0]));
        }
        case ast.YieldExpression n -> {
            object.Self self = (object.Self) env.get("self").orElse(null);
            if (self.block == null) {
                throw evalWithStack(ObjectPackage.newNoBlockGivenLocalJumpError());
            }
            List<object.RubyObject> args;
            try {
                args = orEmpty(evalExpressions(n.arguments, env));
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval yield arguments");
            }
            callContext ctx = new callContext();
            ctx.callContext = ObjectPackage.newCallContext(env, self);
            return self.block.call(ctx, args.toArray(new object.RubyObject[0]));
        }
        case ast.IndexExpression n -> {
            object.RubyObject left;
            try {
                left = eval(n.left, env);
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval IndexExpression left side");
            }
            object.RubyObject index;
            try {
                index = eval(n.index, env);
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval IndexExpression index");
            }
            return evalIndexExpression(left, index);
        }
        case ast.PrefixExpression n -> {
            object.RubyObject right;
            try {
                right = eval(n.right, env);
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval prefix right side");
            }
            return evalPrefixExpression(n.operator, right);
        }
        case ast.InfixExpression n -> {
            object.RubyObject left;
            try {
                left = eval(n.left, env);
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval operator left side");
            }

            if (n.isControlExpression() && !n.mustEvaluateRight() && isTruthy(left)) {
                return left;
            }

            object.RubyObject right;
            try {
                right = eval(n.right, env);
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval operator right side");
            }
            if (n.isControlExpression()) {
                return right;
            }
            callContext ctx = new callContext();
            ctx.callContext = ObjectPackage.newCallContext(env, left);
            return ObjectPackage.send(ctx, n.operator, right);
        }
        case ast.ConditionalExpression n -> {
            return evalConditionalExpression(n, env);
        }
        case ast.ScopedIdentifier n -> {
            object.RubyObject self = env.get("self").orElse(null);
            object.RubyObject outer = env.get(n.outer.value).orElse(null);
            if (outer == null) {
                throw evalWrap(
                        ObjectPackage.newUndefinedLocalVariableOrMethodNameError(self, n.outer.value),
                        "eval scope outer");
            }
            if (!(outer instanceof object.Environment outerEnv)) {
                throw evalWrap(
                        ObjectPackage.newUndefinedLocalVariableOrMethodNameError(self, n.outer.value),
                        "eval scope outer");
            }
            try {
                return eval(n.inner, outerEnv);
            } catch (RuntimeException err) {
                throw evalWrap(err, "eval scope inner");
            }
        }
        case ast.ExceptionHandlingBlock n -> {
            try {
                return eval(n.tryBody, env);
            } catch (RuntimeException err) {
                return handleException(err, n.rescues, env);
            }
        }

        case ast.Comment n -> {
            // ignore comments
            return null;
        }

        default -> {
            throw evalWithStack(ObjectPackage.newException("Unknown AST: %s", goType(node, "ast")));
        }
        }
    }

    /** Go {@code %T} of a pointer to a struct of the given package. */
    private static String goType(Object value, String pkg) {
        if (value == null) {
            return "<nil>";
        }
        String name = value.getClass().getSimpleName();
        if (name.endsWith("_")) {
            name = name.substring(0, name.length() - 1);
        }
        return "*" + pkg + "." + name;
    }

    /** Text of an error as Go's {@code Error()} would give it. */
    private static String errorText(Throwable err) {
        if (err instanceof stackError se) {
            return se.error();
        }
        String message = err.getMessage();
        return message != null ? message : err.toString();
    }

    /** {@code errors.WithMessage(err, msg)} / {@code errors.Wrap(err, msg)}: message prefix, cause kept. */
    private static RuntimeException evalWrap(Throwable err, String msg) {
        return new RuntimeException(msg + ": " + errorText(err), err);
    }

    /** {@code errors.WithStack(err)}. */
    private static RuntimeException evalWithStack(Throwable err) {
        return new RuntimeException(errorText(err), err);
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? new ArrayList<>() : list;
    }

    // go: evaluator.evalProgram
    static object.RubyObject evalProgram(List<ast.Statement> stmts, object.Environment env) {
        object.RubyObject result = null;
        if (stmts != null) {
            for (ast.Statement statement : stmts) {
                if (statement instanceof ast.Comment) {
                    continue;
                }
                try {
                    result = eval(statement, env);
                } catch (RuntimeException err) {
                    throw evalWrap(err, "eval program statement");
                }

                if (result instanceof object.ReturnValue rv) {
                    return rv.value;
                }
            }
        }
        return result;
    }

    // go: evaluator.evalExpressions
    static List<object.RubyObject> evalExpressions(List<ast.Expression> exps, object.Environment env) {
        List<object.RubyObject> result = null;

        if (exps != null) {
            for (ast.Expression e : exps) {
                object.RubyObject evaluated = eval(e, env);
                if (result == null) {
                    result = new ArrayList<>();
                }
                result.add(evaluated);
            }
        }
        return result;
    }

    // go: evaluator.evalPrefixExpression
    static object.RubyObject evalPrefixExpression(String operator, object.RubyObject right) {
        switch (operator) {
        case "!":
            return evalBangOperatorExpression(right);
        case "-":
            return evalMinusPrefixOperatorExpression(right);
        default:
            throw evalWithStack(ObjectPackage.newException("unknown operator: %s%s", operator, right.type()));
        }
    }

    // go: evaluator.evalBangOperatorExpression
    static object.RubyObject evalBangOperatorExpression(object.RubyObject right) {
        if (right == ObjectPackage.TRUE) {
            return ObjectPackage.FALSE;
        } else if (right == ObjectPackage.FALSE) {
            return ObjectPackage.TRUE;
        } else if (right == ObjectPackage.NIL) {
            return ObjectPackage.TRUE;
        }
        return ObjectPackage.FALSE;
    }

    // go: evaluator.evalMinusPrefixOperatorExpression
    static object.RubyObject evalMinusPrefixOperatorExpression(object.RubyObject right) {
        if (right instanceof object.Integer_ i) {
            object.Integer_ result = new object.Integer_();
            result.value = -i.value;
            return result;
        }
        throw evalWithStack(ObjectPackage.newException("unknown operator: -%s", right.type()));
    }

    // go: evaluator.evalConditionalExpression
    static object.RubyObject evalConditionalExpression(ast.ConditionalExpression ce, object.Environment env) {
        object.RubyObject condition = eval(ce.condition, env);
        boolean evaluateConsequence = isTruthy(condition);
        if (ce.isNegated()) {
            evaluateConsequence = !evaluateConsequence;
        }
        if (evaluateConsequence) {
            return eval(ce.consequence, env);
        } else if (ce.alternative != null) {
            return eval(ce.alternative, env);
        } else {
            return ObjectPackage.NIL;
        }
    }

    // go: evaluator.evalIndexExpressionAssignment
    static object.RubyObject evalIndexExpressionAssignment(object.RubyObject left, object.RubyObject index, object.RubyObject right) {
        if (left instanceof object.Array target) {
            if (!(index instanceof object.Integer_ integer)) {
                throw evalWrap(ObjectPackage.newImplicitConversionTypeError(null, index), "eval array index");
            }
            int idx = (int) integer.value;
            if (target.elements == null) {
                target.elements = new ArrayList<>();
            }
            if (idx >= target.elements.size()) {
                // enlarge slice
                while (target.elements.size() <= idx) {
                    target.elements.add(ObjectPackage.NIL);
                }
            }
            target.elements.set(idx, right);
            return right;
        } else if (left instanceof object.Hash target) {
            target.set(index, right);
            return right;
        }
        throw evalWrap(ObjectPackage.newException("assignment target not supported: %s", left.type()),
                "eval IndexExpression Assignment");
    }

    // go: evaluator.evalIndexExpression
    static object.RubyObject evalIndexExpression(object.RubyObject left, object.RubyObject index) {
        if (left instanceof object.Array target) {
            return evalArrayIndexExpression(target, index);
        } else if (left instanceof object.Hash target) {
            return evalHashIndexExpression(target, index);
        }
        throw evalWithStack(ObjectPackage.newException("index operator not supported: %s", left.type()));
    }

    // go: evaluator.evalArrayIndexExpression
    static object.RubyObject evalArrayIndexExpression(object.Array arrayObject, object.RubyObject index) {
        long idx = ((object.Integer_) index).value;
        int size = arrayObject.elements == null ? 0 : arrayObject.elements.size();
        long maxNegative = -(long) size;
        long maxPositive = maxNegative * -1 - 1;
        if (maxPositive < 0) {
            return ObjectPackage.NIL;
        }

        if (idx > 0 && idx > maxPositive) {
            return ObjectPackage.NIL;
        }
        if (idx < 0 && idx < maxNegative) {
            return ObjectPackage.NIL;
        }
        if (idx < 0) {
            return arrayObject.elements.get(size + (int) idx);
        }
        return arrayObject.elements.get((int) idx);
    }

    // go: evaluator.evalHashIndexExpression
    static object.RubyObject evalHashIndexExpression(object.Hash hash, object.RubyObject index) {
        return hash.get(index).orElse(ObjectPackage.NIL);
    }

    // go: evaluator.evalBlockStatement
    static object.RubyObject evalBlockStatement(ast.BlockStatement block, object.Environment env) {
        object.RubyObject result = null;
        if (block.statements != null) {
            for (ast.Statement statement : block.statements) {
                result = eval(statement, env);
                if (result != null) {
                    String rt = result.type();
                    if (rt.equals(ObjectPackage.RETURN_VALUE_OBJ)) {
                        return result;
                    }
                }
            }
        }
        if (result == null) {
            return ObjectPackage.NIL;
        }
        return result;
    }

    // go: evaluator.evalIdentifier
    static object.RubyObject evalIdentifier(ast.Identifier node, object.Environment env) {
        java.util.Optional<object.RubyObject> val = env.get(node.value);
        if (val.isPresent()) {
            return val.get();
        }

        if (node.isConstant()) {
            throw evalWrap(ObjectPackage.newUninitializedConstantNameError(node.value), "eval identifier");
        }

        object.RubyObject self = env.get("self").orElse(null);
        callContext context = new callContext();
        context.callContext = ObjectPackage.newCallContext(env, self);
        try {
            return ObjectPackage.send(context, node.value);
        } catch (RuntimeException err) {
            throw evalWrap(ObjectPackage.newUndefinedLocalVariableOrMethodNameError(self, node.value),
                    "eval ident as method call");
        }
    }

    // go: evaluator.unwrapReturnValue
    static object.RubyObject unwrapReturnValue(object.RubyObject obj) {
        if (obj instanceof object.ReturnValue returnValue) {
            return returnValue.value;
        }
        return obj;
    }

    // go: evaluator.handleException
    static object.RubyObject handleException(Throwable err, List<ast.RescueBlock> rescues, object.Environment env) {
        if (err != null && (rescues == null || rescues.isEmpty())) {
            throw rethrow(err);
        }
        object.RubyObject errorObject = (object.RubyObject) err;
        String errClass = errorObject.class_().name();
        object.Environment rescueEnv = ObjectPackage.withScopedLocalVariables(env);

        ast.RescueBlock catchAll = null;
        for (ast.RescueBlock r : rescues) {
            if (r.exceptionClasses == null || r.exceptionClasses.isEmpty()) {
                catchAll = r;
                continue;
            }
            if (r.exception != null) {
                rescueEnv.set(r.exception.value, errorObject);
            }
            for (ast.Identifier cl : r.exceptionClasses) {
                if (cl.value.equals(errClass)) {
                    return eval(r.body, rescueEnv);
                }
            }
        }

        if (catchAll != null) {
            List<String> ancestors = getAncestors(errorObject);
            java.util.Collections.sort(ancestors);
            // sort.SearchStrings: insertion index of the first element >= "StandardError"
            int found = java.util.Collections.binarySearch(ancestors, "StandardError");
            int searchIndex = found >= 0 ? found : -found - 1;
            if (searchIndex >= ancestors.size()) {
                throw rethrow(err);
            }

            if (catchAll.exception != null) {
                rescueEnv.set(catchAll.exception.value, errorObject);
            }
            return eval(catchAll.body, rescueEnv);
        }

        throw rethrow(err);
    }

    private static RuntimeException rethrow(Throwable err) {
        if (err instanceof RuntimeException re) {
            return re;
        }
        if (err instanceof Error e) {
            throw e;
        }
        return new RuntimeException(err);
    }

    // go: evaluator.getAncestors
    static List<String> getAncestors(object.RubyObject obj) {
        object.RubyClass class_ = obj.class_();
        if (obj instanceof object.RubyClass c) {
            class_ = c;
        }
        List<String> ancestors = new ArrayList<>();
        ancestors.add(class_.name());

        object.RubyClass superClass = class_.superClass();
        if (superClass != null) {
            List<String> superAncestors = getAncestors((object.RubyClassObject) superClass);
            ancestors.addAll(superAncestors);
        }
        return ancestors;
    }

    // go: evaluator.isTruthy
    static boolean isTruthy(object.RubyObject obj) {
        if (obj == ObjectPackage.NIL) {
            return false;
        } else if (obj == ObjectPackage.TRUE) {
            return true;
        } else if (obj == ObjectPackage.FALSE) {
            return false;
        }
        return true;
    }

    // go: evaluator.IsError
    public static boolean isError(object.RubyObject obj) {
        if (obj != null) {
            return obj.type().equals(ObjectPackage.EXCEPTION_OBJ);
        }
        return false;
    }

    // go: evaluator.nativeBoolToBooleanObject
    static object.RubyObject nativeBoolToBooleanObject(boolean input) {
        if (input) {
            return ObjectPackage.TRUE;
        }
        return ObjectPackage.FALSE;
    }

    // go: evaluator.newRuntime
    static runtime newRuntime() {
        return new _runtime();
    }
}
