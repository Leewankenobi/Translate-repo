package goruby.evaluator;

import goruby.ast.Assignment;
import goruby.ast.ArrayLiteral;
import goruby.ast.BlockExpression;
import goruby.ast.BlockStatement;
import goruby.ast.ClassExpression;
import goruby.ast.Comment;
import goruby.ast.ConditionalExpression;
import goruby.ast.ContextCallExpression;
import goruby.ast.ExceptionHandlingBlock;
import goruby.ast.Expression;
import goruby.ast.ExpressionList;
import goruby.ast.ExpressionStatement;
import goruby.ast.FunctionLiteral;
import goruby.ast.Global;
import goruby.ast.HashLiteral;
import goruby.ast.Identifier;
import goruby.ast.IndexExpression;
import goruby.ast.InfixExpression;
import goruby.ast.InstanceVariable;
import goruby.ast.IntegerLiteral;
import goruby.ast.Keyword__FILE__;
import goruby.ast.ModuleExpression;
import goruby.ast.Nil;
import goruby.ast.Node;
import goruby.ast.PrefixExpression;
import goruby.ast.Program;
import goruby.ast.RescueBlock;
import goruby.ast.ReturnStatement;
import goruby.ast.ScopedIdentifier;
import goruby.ast.Statement;
import goruby.ast.StringLiteral;
import goruby.ast.SymbolLiteral;
import goruby.ast.YieldExpression;
import goruby.object.Array;
import goruby.object.EnvEntryInfo;
import goruby.object.Environment;
import goruby.object.Function;
import goruby.object.Hash;
import goruby.object.Objects;
import goruby.object.Proc;
import goruby.object.ReturnValue;
import goruby.object.RubyClassObject;
import goruby.object.RubyObject;
import goruby.object.Self;
import goruby.object.String_;
import goruby.object.Symbol;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Evaluators {
    private Evaluators() {}

    // go: evaluator.wrapStack
    static RuntimeException wrapStack(Throwable err, Node node, Node root, goruby.gotoken.File file) {
        StackError stackError = new StackError();
        stackError.underlyingError = err;
        stackError.node = node;
        stackError.root = root;
        stackError.file = file;
        return stackError;
    }

    // go: evaluator.expandToArrayIfNeeded
    static RubyObject expandToArrayIfNeeded(RubyObject obj) {
        if (!(obj instanceof RubyObjects arr)) {
            return obj;
        }
        return goruby.object.Objects.newArray(arr.toArray(new RubyObject[0]));
    }

    /** Eval evaluates the given node and traverses recursive over its children. */
    // go: evaluator.Eval
    public static RubyObject eval(Node node, Environment env) {
        switch (node) {
            // Statements
            case Program program -> {
                return evalProgram(program.statements, env);
            }
            case ExpressionStatement stmt -> {
                return eval(stmt.expression, env);
            }
            case ReturnStatement ret -> {
                RubyObject val;
                try {
                    val = eval(ret.returnValue, env);
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval of return statement");
                }
                ReturnValue returnValue = new ReturnValue();
                returnValue.value = val;
                return returnValue;
            }
            case BlockStatement block -> {
                return evalBlockStatement(block, env);
            }

            // Literals
            case IntegerLiteral intLit -> {
                return Objects.newInteger(intLit.value);
            }
            case goruby.ast.Boolean_ boolLit -> {
                return nativeBoolToBooleanObject(boolLit.value);
            }
            case Nil nil -> {
                return Objects.NIL;
            }
            case goruby.ast.Self selfLit -> {
                return env.get("self").orElse(null);
            }
            case Keyword__FILE__ file -> {
                String_ str = new String_();
                str.value = file.filename;
                return str;
            }
            case InstanceVariable ivar -> {
                RubyObject self = env.get("self").orElse(null);
                Self selfObj = (Self) self;
                if (!(selfObj.rubyObject instanceof Environment selfAsEnv)) {
                    throw Objects.newSyntaxError(
                        new IllegalStateException("instance variable not allowed for " + selfObj.name));
                }
                return selfAsEnv.get(ivar.toString()).orElse(Objects.NIL);
            }
            case Identifier ident -> {
                return evalIdentifier(ident, env);
            }
            case Global global -> {
                return env.get(global.value).orElse(Objects.NIL);
            }
            case StringLiteral strLit -> {
                String_ str = new String_();
                str.value = strLit.value;
                return str;
            }
            case SymbolLiteral symLit -> {
                switch (symLit.value) {
                    case Identifier value -> {
                        Symbol sym = new Symbol();
                        sym.value = value.value;
                        return sym;
                    }
                    case StringLiteral value -> {
                        RubyObject str;
                        try {
                            str = eval(value, env);
                        } catch (RuntimeException e) {
                            throw withMessage(e, "eval symbol literal string");
                        }
                        if (str instanceof String_ s) {
                            Symbol sym = new Symbol();
                            sym.value = s.value;
                            return sym;
                        }
                        throw new IllegalStateException(
                            "error while parsing SymbolLiteral: expected *object.String, got " + goType(str, "object"));
                    }
                    case null, default -> {
                        throw Objects.newSyntaxError(
                            new IllegalStateException("malformed symbol AST: " + goType(symLit.value, "ast")));
                    }
                }
            }
            case FunctionLiteral fn -> {
                RubyObject context = env.get("self").orElse(null);
                boolean inClassOrModule = ((Self) context).rubyObject instanceof Environment;
                if (fn.receiver != null) {
                    RubyObject rec;
                    try {
                        rec = eval(fn.receiver, env);
                    } catch (RuntimeException e) {
                        throw withMessage(e, "eval function receiver");
                    }
                    context = rec;
                    boolean recIsEnv = context instanceof Environment;
                    if (recIsEnv || inClassOrModule) {
                        inClassOrModule = true;
                        context = (RubyClassObject) context.class_();
                    }
                }
                List<goruby.object.FunctionParameter> params = new ArrayList<>();
                for (goruby.ast.FunctionParameter param : fn.parameters) {
                    RubyObject def;
                    try {
                        def = eval(param.default_, env);
                    } catch (RuntimeException e) {
                        throw withMessage(e, "eval function literal param");
                    }
                    goruby.object.FunctionParameter p = new goruby.object.FunctionParameter();
                    p.name = param.name.value;
                    p.default_ = def;
                    params.add(p);
                }
                Function function = new Function();
                function.parameters = params;
                function.env = env;
                function.body = fn.body;
                RubyObject extended = Objects.addMethod(context, fn.name.value, function);
                if (fn.receiver != null && !inClassOrModule) {
                    EnvEntryInfo envInfo = Objects.envStat(env, context).orElse(null);
                    envInfo.env().set(fn.receiver.value, extended);
                }
                Symbol sym = new Symbol();
                sym.value = fn.name.value;
                return sym;
            }
            case BlockExpression blockExp -> {
                Proc block = new Proc();
                block.parameters = blockExp.parameters;
                block.body = blockExp.body;
                block.env = env;
                return block;
            }
            case ArrayLiteral arrLit -> {
                List<RubyObject> elements;
                try {
                    elements = evalExpressions(arrLit.elements, env);
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval array literal");
                }
                Array array = new Array();
                array.elements = elements;
                return array;
            }
            case HashLiteral hashLit -> {
                Hash hash = new Hash();
                for (Map.Entry<Expression, Expression> entry : hashLit.map.entrySet()) {
                    RubyObject key;
                    try {
                        key = eval(entry.getKey(), env);
                    } catch (RuntimeException e) {
                        throw withMessage(e, "eval hash key");
                    }
                    RubyObject value;
                    try {
                        value = eval(entry.getValue(), env);
                    } catch (RuntimeException e) {
                        throw withMessage(e, "eval hash value");
                    }
                    hash.set(key, value);
                }
                return hash;
            }
            case ExpressionList list -> {
                RubyObjects objects = new RubyObjects();
                for (Expression e : list) {
                    RubyObject obj;
                    try {
                        obj = eval(e, env);
                    } catch (RuntimeException ex) {
                        throw withMessage(ex, "eval expression list");
                    }
                    objects.add(obj);
                }
                return objects;
            }

            // Expressions
            case Assignment assignment -> {
                RubyObject right;
                try {
                    right = eval(assignment.right, env);
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval right hand Assignment side");
                }

                switch (assignment.left) {
                    case IndexExpression left -> {
                        RubyObject indexLeft;
                        try {
                            indexLeft = eval(left.left, env);
                        } catch (RuntimeException e) {
                            throw withMessage(e, "eval left hand Assignment side: eval left side of IndexExpression");
                        }
                        RubyObject index;
                        try {
                            index = eval(left.index, env);
                        } catch (RuntimeException e) {
                            throw withMessage(e, "eval left hand Assignment side: eval right side of IndexExpression");
                        }
                        return evalIndexExpressionAssignment(indexLeft, index, expandToArrayIfNeeded(right));
                    }
                    case InstanceVariable left -> {
                        RubyObject self = env.get("self").orElse(null);
                        Self selfObj = (Self) self;
                        if (!(selfObj.rubyObject instanceof Environment selfAsEnv)) {
                            throw withMessage(
                                Objects.newSyntaxError(
                                    new IllegalStateException("instance variable not allowed for " + selfObj.name)),
                                "eval left hand Assignment side");
                        }
                        right = expandToArrayIfNeeded(right);
                        selfAsEnv.set(left.toString(), right);
                        return right;
                    }
                    case Identifier left -> {
                        right = expandToArrayIfNeeded(right);
                        env.set(left.value, right);
                        return right;
                    }
                    case Global left -> {
                        right = expandToArrayIfNeeded(right);
                        env.setGlobal(left.value, right);
                        return right;
                    }
                    case ExpressionList left -> {
                        List<RubyObject> values = new ArrayList<>();
                        if (right instanceof RubyObjects list) {
                            values.addAll(list);
                        } else {
                            values.add(right);
                        }
                        if (left.size() > values.size()) {
                            // enlarge slice
                            while (values.size() <= left.size()) {
                                values.add(Objects.NIL);
                            }
                        }
                        for (int i = 0; i < left.size(); i++) {
                            Expression exp = left.get(i);
                            if (exp instanceof InstanceVariable) {
                                RubyObject self = env.get("self").orElse(null);
                                Self selfObj = (Self) self;
                                if (!(selfObj.rubyObject instanceof Environment selfAsEnv)) {
                                    throw withMessage(
                                        Objects.newSyntaxError(
                                            new IllegalStateException(
                                                "instance variable not allowed for " + selfObj.name)),
                                        "eval left hand Assignment side");
                                }
                                selfAsEnv.set(exp.toString(), values.get(i));
                                continue;
                            }
                            if (exp instanceof IndexExpression indexExp) {
                                RubyObject indexLeft;
                                try {
                                    indexLeft = eval(indexExp.left, env);
                                } catch (RuntimeException e) {
                                    throw withMessage(
                                        e, "eval left hand Assignment side: eval left side of IndexExpression");
                                }
                                RubyObject index;
                                try {
                                    index = eval(indexExp.index, env);
                                } catch (RuntimeException e) {
                                    throw withMessage(
                                        e, "eval left hand Assignment side: eval right side of IndexExpression");
                                }
                                try {
                                    evalIndexExpressionAssignment(indexLeft, index, values.get(i));
                                } catch (RuntimeException e) {
                                    // the original ignores the result and the error of this call
                                    if (!isGoError(e)) {
                                        throw e;
                                    }
                                }
                                continue;
                            }
                            env.set(exp.toString(), values.get(i));
                        }
                        return expandToArrayIfNeeded(right);
                    }
                    case null, default -> {
                        throw Objects.newSyntaxError(
                            new IllegalStateException("Assignment not supported to " + goType(assignment.left, "ast")));
                    }
                }
            }
            case ModuleExpression moduleExp -> {
                RubyObject module = env.get(moduleExp.name.value).orElse(null);
                if (module == null) {
                    module = Objects.newModule(moduleExp.name.value, env);
                }
                Environment moduleEnv = (Environment) module;
                Self moduleSelf = new Self();
                moduleSelf.rubyObject = module;
                moduleSelf.name = moduleExp.name.value;
                moduleEnv.set("self", moduleSelf);
                RubyObject bodyReturn;
                try {
                    bodyReturn = eval(moduleExp.body, moduleEnv);
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval Module body");
                }
                RubyObject selfObject = moduleEnv.get("self").orElse(null);
                Self self = (Self) selfObject;
                env.set(moduleExp.name.value, self.rubyObject);
                return bodyReturn;
            }
            case ClassExpression classExp -> {
                String superClassName = "Object";
                if (classExp.superClass != null) {
                    superClassName = classExp.superClass.value;
                }
                RubyObject superClass = env.get(superClassName).orElse(null);
                if (superClass == null) {
                    throw wrap(
                        Objects.newUninitializedConstantNameError(superClassName), "eval class superclass");
                }
                RubyObject class_ = env.get(classExp.name.value).orElse(null);
                if (class_ == null) {
                    class_ = Objects.newClass(classExp.name.value, (RubyClassObject) superClass, env);
                }
                Environment classEnv = (Environment) class_;
                Self classSelf = new Self();
                classSelf.rubyObject = class_;
                classSelf.name = classExp.name.value;
                classEnv.set("self", classSelf);
                RubyObject bodyReturn;
                try {
                    bodyReturn = eval(classExp.body, classEnv);
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval class body");
                }
                RubyObject selfObject = classEnv.get("self").orElse(null);
                Self self = (Self) selfObject;
                env.set(classExp.name.value, self.rubyObject);
                return bodyReturn;
            }
            case ContextCallExpression call -> {
                RubyObject context;
                try {
                    context = eval(call.context, env);
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval method call receiver");
                }
                if (context == null) {
                    context = env.get("self").orElse(null);
                }
                List<RubyObject> args;
                try {
                    args = new ArrayList<>(evalExpressions(call.arguments, env));
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval method call arguments");
                }
                if (call.block != null) {
                    RubyObject block;
                    try {
                        block = eval(call.block, env);
                    } catch (RuntimeException e) {
                        throw withMessage(e, "eval method call block");
                    }
                    args.add(block);
                }
                CallContext callContext = new CallContext();
                callContext.callContext = Objects.newCallContext(env, context);
                return Objects.send(callContext, call.function.value, args.toArray(new RubyObject[0]));
            }
            case YieldExpression yieldExp -> {
                RubyObject selfObject = env.get("self").orElse(null);
                Self self = (Self) selfObject;
                if (self.block == null) {
                    throw Objects.newNoBlockGivenLocalJumpError();
                }
                List<RubyObject> args;
                try {
                    args = evalExpressions(yieldExp.arguments, env);
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval yield arguments");
                }
                CallContext callContext = new CallContext();
                callContext.callContext = Objects.newCallContext(env, self);
                return self.block.call(callContext, args.toArray(new RubyObject[0]));
            }
            case IndexExpression indexExp -> {
                RubyObject left;
                try {
                    left = eval(indexExp.left, env);
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval IndexExpression left side");
                }
                RubyObject index;
                try {
                    index = eval(indexExp.index, env);
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval IndexExpression index");
                }
                return evalIndexExpression(left, index);
            }
            case PrefixExpression prefix -> {
                RubyObject right;
                try {
                    right = eval(prefix.right, env);
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval prefix right side");
                }
                return evalPrefixExpression(prefix.operator, right);
            }
            case InfixExpression infix -> {
                RubyObject left;
                try {
                    left = eval(infix.left, env);
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval operator left side");
                }

                if (infix.isControlExpression() && !infix.mustEvaluateRight() && isTruthy(left)) {
                    return left;
                }

                RubyObject right;
                try {
                    right = eval(infix.right, env);
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval operator right side");
                }
                if (infix.isControlExpression()) {
                    return right;
                }
                CallContext context = new CallContext();
                context.callContext = Objects.newCallContext(env, left);
                return Objects.send(context, infix.operator, right);
            }
            case ConditionalExpression conditional -> {
                return evalConditionalExpression(conditional, env);
            }
            case ScopedIdentifier scoped -> {
                RubyObject self = env.get("self").orElse(null);
                RubyObject outer = env.get(scoped.outer.value).orElse(null);
                if (outer == null) {
                    throw wrap(
                        Objects.newUndefinedLocalVariableOrMethodNameError(self, scoped.outer.value),
                        "eval scope outer");
                }
                if (!(outer instanceof Environment outerEnv)) {
                    throw wrap(
                        Objects.newUndefinedLocalVariableOrMethodNameError(self, scoped.outer.value),
                        "eval scope outer");
                }
                try {
                    return eval(scoped.inner, outerEnv);
                } catch (RuntimeException e) {
                    throw withMessage(e, "eval scope inner");
                }
            }
            case ExceptionHandlingBlock handling -> {
                RubyObject bodyReturn;
                try {
                    bodyReturn = eval(handling.tryBody, env);
                } catch (RuntimeException e) {
                    if (!isGoError(e)) {
                        throw e;
                    }
                    return handleException(e, handling.rescues, env);
                }
                return bodyReturn;
            }

            case Comment comment -> {
                // ignore comments
                return null;
            }

            case null -> {
                return null;
            }
            default -> {
                throw Objects.newException("Unknown AST: %s", goType(node, "ast"));
            }
        }
    }

    /** errors.WithMessage: the message is prefixed, the cause kept. */
    private static RuntimeException withMessage(Throwable err, String message) {
        return new IllegalStateException(message + ": " + err.getMessage(), err);
    }

    /** errors.Wrap: same message format as WithMessage. */
    private static RuntimeException wrap(Throwable err, String message) {
        return withMessage(err, message);
    }

    /** Whether the exception stands for a Go `error` value (Ruby error or plain error), not a Go panic. */
    private static boolean isGoError(RuntimeException e) {
        return e instanceof RubyObject || e instanceof IllegalStateException || e instanceof StackError;
    }

    /** Go's `%T` for a value of the given package: `*pkg.Name`, `<nil>` for nil. */
    private static String goType(Object o, String pkg) {
        if (o == null) {
            return "<nil>";
        }
        String name = o.getClass().getSimpleName();
        if (name.endsWith("_")) {
            name = name.substring(0, name.length() - 1);
        }
        if (o instanceof ExpressionList) {
            return pkg + ".ExpressionList";
        }
        return "*" + pkg + "." + name;
    }

    // go: evaluator.evalProgram
    static RubyObject evalProgram(List<Statement> stmts, Environment env) {
        RubyObject result = null;
        for (Statement statement : stmts) {
            if (statement instanceof Comment) {
                continue;
            }
            try {
                result = eval(statement, env);
            } catch (RuntimeException e) {
                if (!isGoError(e)) {
                    throw e;
                }
                throw withMessage(e, "eval program statement");
            }

            if (result instanceof ReturnValue returnValue) {
                return returnValue.value;
            }
        }
        return result;
    }

    // go: evaluator.evalExpressions
    static List<RubyObject> evalExpressions(List<Expression> exps, Environment env) {
        List<RubyObject> result = new ArrayList<>();
        for (Expression e : exps) {
            result.add(eval(e, env));
        }
        return result;
    }

    // go: evaluator.evalPrefixExpression
    static RubyObject evalPrefixExpression(String operator, RubyObject right) {
        switch (operator) {
            case "!":
                return evalBangOperatorExpression(right);
            case "-":
                return evalMinusPrefixOperatorExpression(right);
            default:
                throw Objects.newException("unknown operator: %s%s", operator, right.type().value());
        }
    }

    // go: evaluator.evalBangOperatorExpression
    static RubyObject evalBangOperatorExpression(RubyObject right) {
        if (right == Objects.TRUE) {
            return Objects.FALSE;
        } else if (right == Objects.FALSE) {
            return Objects.TRUE;
        } else if (right == Objects.NIL) {
            return Objects.TRUE;
        }
        return Objects.FALSE;
    }

    // go: evaluator.evalMinusPrefixOperatorExpression
    static RubyObject evalMinusPrefixOperatorExpression(RubyObject right) {
        if (right instanceof goruby.object.Integer_ integer) {
            goruby.object.Integer_ result = new goruby.object.Integer_();
            result.value = -integer.value;
            return result;
        }
        throw Objects.newException("unknown operator: -%s", right.type().value());
    }

    // go: evaluator.evalConditionalExpression
    static RubyObject evalConditionalExpression(ConditionalExpression ce, Environment env) {
        RubyObject condition = eval(ce.condition, env);
        boolean evaluateConsequence = isTruthy(condition);
        if (ce.isNegated()) {
            evaluateConsequence = !evaluateConsequence;
        }
        if (evaluateConsequence) {
            return eval(ce.consequence, env);
        } else if (ce.alternative != null) {
            return eval(ce.alternative, env);
        } else {
            return Objects.NIL;
        }
    }

    // go: evaluator.evalIndexExpressionAssignment
    static RubyObject evalIndexExpressionAssignment(RubyObject left, RubyObject index, RubyObject right) {
        if (left instanceof goruby.object.Array target) {
            if (!(index instanceof goruby.object.Integer_ integer)) {
                throw wrap(Objects.newImplicitConversionTypeError(null, index), "eval array index");
            }
            int idx = (int) integer.value;
            if (idx >= target.elements.size()) {
                // enlarge slice
                while (target.elements.size() <= idx) {
                    target.elements.add(Objects.NIL);
                }
            }
            target.elements.set(idx, right);
            return right;
        } else if (left instanceof goruby.object.Hash target) {
            target.set(index, right);
            return right;
        }
        throw wrap(
            Objects.newException("assignment target not supported: %s", left.type().value()),
            "eval IndexExpression Assignment");
    }

    // go: evaluator.evalIndexExpression
    static RubyObject evalIndexExpression(RubyObject left, RubyObject index) {
        if (left instanceof goruby.object.Array target) {
            return evalArrayIndexExpression(target, index);
        } else if (left instanceof goruby.object.Hash target) {
            return evalHashIndexExpression(target, index);
        }
        throw Objects.newException("index operator not supported: %s", left.type().value());
    }

    // go: evaluator.evalArrayIndexExpression
    static RubyObject evalArrayIndexExpression(goruby.object.Array arrayObject, RubyObject index) {
        long idx = ((goruby.object.Integer_) index).value;
        long maxNegative = -(long) arrayObject.elements.size();
        long maxPositive = maxNegative * -1 - 1;
        if (maxPositive < 0) {
            return Objects.NIL;
        }

        if (idx > 0 && idx > maxPositive) {
            return Objects.NIL;
        }
        if (idx < 0 && idx < maxNegative) {
            return Objects.NIL;
        }
        if (idx < 0) {
            return arrayObject.elements.get(arrayObject.elements.size() + (int) idx);
        }
        return arrayObject.elements.get((int) idx);
    }

    // go: evaluator.evalHashIndexExpression
    static RubyObject evalHashIndexExpression(goruby.object.Hash hash, RubyObject index) {
        return hash.get(index).orElse(Objects.NIL);
    }

    // go: evaluator.evalBlockStatement
    static RubyObject evalBlockStatement(BlockStatement block, Environment env) {
        RubyObject result = null;
        for (Statement statement : block.statements) {
            result = eval(statement, env);
            if (result != null) {
                if (result.type().equals(goruby.object.Type.RETURN_VALUE_OBJ)) {
                    return result;
                }
            }
        }
        if (result == null) {
            return Objects.NIL;
        }
        return result;
    }

    // go: evaluator.evalIdentifier
    static RubyObject evalIdentifier(Identifier node, Environment env) {
        RubyObject val = env.get(node.value).orElse(null);
        if (val != null) {
            return val;
        }

        if (node.isConstant()) {
            throw wrap(Objects.newUninitializedConstantNameError(node.value), "eval identifier");
        }

        RubyObject self = env.get("self").orElse(null);
        CallContext context = new CallContext();
        context.callContext = Objects.newCallContext(env, self);
        try {
            return Objects.send(context, node.value);
        } catch (RuntimeException e) {
            if (!isGoError(e)) {
                throw e;
            }
            throw wrap(
                Objects.newUndefinedLocalVariableOrMethodNameError(self, node.value), "eval ident as method call");
        }
    }

    // go: evaluator.unwrapReturnValue
    static RubyObject unwrapReturnValue(RubyObject obj) {
        if (obj instanceof ReturnValue returnValue) {
            return returnValue.value;
        }
        return obj;
    }

    // go: evaluator.handleException
    static RubyObject handleException(Throwable err, List<RescueBlock> rescues, Environment env) {
        if (err != null && rescues.isEmpty()) {
            throw sneaky(err);
        }
        RubyObject errorObject = (RubyObject) err;
        String errClass = errorObject.class_().name();
        Environment rescueEnv = Objects.withScopedLocalVariables(env);

        RescueBlock catchAll = null;
        for (RescueBlock r : rescues) {
            if (r.exceptionClasses.isEmpty()) {
                catchAll = r;
                continue;
            }
            if (r.exception != null) {
                rescueEnv.set(r.exception.value, errorObject);
            }
            for (Identifier cl : r.exceptionClasses) {
                if (cl.value.equals(errClass)) {
                    return eval(r.body, rescueEnv);
                }
            }
        }

        if (catchAll != null) {
            List<String> ancestors = getAncestors(errorObject);
            java.util.Collections.sort(ancestors);
            // sort.SearchStrings: insertion index of "StandardError"
            int found = java.util.Collections.binarySearch(ancestors, "StandardError");
            int searchIndex = found >= 0 ? found : -found - 1;
            if (searchIndex >= ancestors.size()) {
                throw sneaky(err);
            }

            if (catchAll.exception != null) {
                rescueEnv.set(catchAll.exception.value, errorObject);
            }
            return eval(catchAll.body, rescueEnv);
        }

        throw sneaky(err);
    }

    /** Rethrows a Go `error` value that is returned as-is. */
    private static RuntimeException sneaky(Throwable err) {
        if (err instanceof RuntimeException re) {
            return re;
        }
        return new IllegalStateException(err.getMessage(), err);
    }

    // go: evaluator.getAncestors
    static List<String> getAncestors(RubyObject obj) {
        goruby.object.RubyClass class_ = obj.class_();
        if (obj instanceof goruby.object.RubyClass c) {
            class_ = c;
        }
        List<String> ancestors = new ArrayList<>();
        ancestors.add(class_.name());

        goruby.object.RubyClass superClass = class_.superClass();
        if (superClass != null) {
            List<String> superAncestors = getAncestors((RubyClassObject) superClass);
            ancestors.addAll(superAncestors);
        }
        return ancestors;
    }

    // go: evaluator.isTruthy
    static boolean isTruthy(RubyObject obj) {
        if (obj == Objects.NIL) {
            return false;
        } else if (obj == Objects.TRUE) {
            return true;
        } else if (obj == Objects.FALSE) {
            return false;
        }
        return true;
    }

    // go: evaluator.IsError
    public static boolean isError(RubyObject obj) {
        if (obj != null) {
            return obj.type().equals(goruby.object.Type.EXCEPTION_OBJ);
        }
        return false;
    }

    // go: evaluator.nativeBoolToBooleanObject
    static RubyObject nativeBoolToBooleanObject(boolean input) {
        if (input) {
            return Objects.TRUE;
        }
        return Objects.FALSE;
    }

    // go: evaluator.newRuntime
    static Runtime_ newRuntime() {
        return new _Runtime();
    }

}
