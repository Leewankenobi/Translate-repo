package evaluator;

import java.util.List;

/** Package-level declarations of Go package evaluator. */
public final class EvaluatorPackage {
    private EvaluatorPackage() {}

    // go: evaluator.wrapStack
    static Throwable wrapStack(Throwable err, ast.Node node, ast.Node root, go.token.File file) {
        throw new Error("TODO: evaluator.wrapStack");
    }

    // go: evaluator.expandToArrayIfNeeded
    static object.RubyObject expandToArrayIfNeeded(object.RubyObject obj) {
        throw new Error("TODO: evaluator.expandToArrayIfNeeded");
    }

    // go: evaluator.Eval
    public static object.RubyObject eval(ast.Node node, object.Environment env) {
        throw new Error("TODO: evaluator.Eval");
    }

    // go: evaluator.evalProgram
    static object.RubyObject evalProgram(List<ast.Statement> stmts, object.Environment env) {
        throw new Error("TODO: evaluator.evalProgram");
    }

    // go: evaluator.evalExpressions
    static List<object.RubyObject> evalExpressions(List<ast.Expression> exps, object.Environment env) {
        throw new Error("TODO: evaluator.evalExpressions");
    }

    // go: evaluator.evalPrefixExpression
    static object.RubyObject evalPrefixExpression(String operator, object.RubyObject right) {
        throw new Error("TODO: evaluator.evalPrefixExpression");
    }

    // go: evaluator.evalBangOperatorExpression
    static object.RubyObject evalBangOperatorExpression(object.RubyObject right) {
        throw new Error("TODO: evaluator.evalBangOperatorExpression");
    }

    // go: evaluator.evalMinusPrefixOperatorExpression
    static object.RubyObject evalMinusPrefixOperatorExpression(object.RubyObject right) {
        throw new Error("TODO: evaluator.evalMinusPrefixOperatorExpression");
    }

    // go: evaluator.evalConditionalExpression
    static object.RubyObject evalConditionalExpression(ast.ConditionalExpression ce, object.Environment env) {
        throw new Error("TODO: evaluator.evalConditionalExpression");
    }

    // go: evaluator.evalIndexExpressionAssignment
    static object.RubyObject evalIndexExpressionAssignment(object.RubyObject left, object.RubyObject index, object.RubyObject right) {
        throw new Error("TODO: evaluator.evalIndexExpressionAssignment");
    }

    // go: evaluator.evalIndexExpression
    static object.RubyObject evalIndexExpression(object.RubyObject left, object.RubyObject index) {
        throw new Error("TODO: evaluator.evalIndexExpression");
    }

    // go: evaluator.evalArrayIndexExpression
    static object.RubyObject evalArrayIndexExpression(object.Array arrayObject, object.RubyObject index) {
        throw new Error("TODO: evaluator.evalArrayIndexExpression");
    }

    // go: evaluator.evalHashIndexExpression
    static object.RubyObject evalHashIndexExpression(object.Hash hash, object.RubyObject index) {
        throw new Error("TODO: evaluator.evalHashIndexExpression");
    }

    // go: evaluator.evalBlockStatement
    static object.RubyObject evalBlockStatement(ast.BlockStatement block, object.Environment env) {
        throw new Error("TODO: evaluator.evalBlockStatement");
    }

    // go: evaluator.evalIdentifier
    static object.RubyObject evalIdentifier(ast.Identifier node, object.Environment env) {
        throw new Error("TODO: evaluator.evalIdentifier");
    }

    // go: evaluator.unwrapReturnValue
    static object.RubyObject unwrapReturnValue(object.RubyObject obj) {
        throw new Error("TODO: evaluator.unwrapReturnValue");
    }

    // go: evaluator.handleException
    static object.RubyObject handleException(Throwable err, List<ast.RescueBlock> rescues, object.Environment env) {
        throw new Error("TODO: evaluator.handleException");
    }

    // go: evaluator.getAncestors
    static List<String> getAncestors(object.RubyObject obj) {
        throw new Error("TODO: evaluator.getAncestors");
    }

    // go: evaluator.isTruthy
    static boolean isTruthy(object.RubyObject obj) {
        throw new Error("TODO: evaluator.isTruthy");
    }

    // go: evaluator.IsError
    public static boolean isError(object.RubyObject obj) {
        throw new Error("TODO: evaluator.IsError");
    }

    // go: evaluator.nativeBoolToBooleanObject
    static object.RubyObject nativeBoolToBooleanObject(boolean input) {
        throw new Error("TODO: evaluator.nativeBoolToBooleanObject");
    }

    // go: evaluator.newRuntime
    static runtime newRuntime() {
        throw new Error("TODO: evaluator.newRuntime");
    }
}
