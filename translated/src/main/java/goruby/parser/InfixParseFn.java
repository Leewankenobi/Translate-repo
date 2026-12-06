package goruby.parser;

import goruby.ast.Expression;

// go: parser.infixParseFn
@FunctionalInterface
interface InfixParseFn {
    Expression apply(Expression left);
}
