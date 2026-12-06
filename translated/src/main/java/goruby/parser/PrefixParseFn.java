package goruby.parser;

import goruby.ast.Expression;

// go: parser.prefixParseFn
@FunctionalInterface
interface PrefixParseFn {
    Expression apply();
}
