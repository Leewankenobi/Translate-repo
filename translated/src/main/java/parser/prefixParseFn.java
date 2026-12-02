package parser;

import ast.Expression;

// go: parser.prefixParseFn
@FunctionalInterface
interface prefixParseFn {
    Expression invoke();
}
