package parser;

import ast.Expression;

// go: parser.infixParseFn
@FunctionalInterface
interface infixParseFn {
    Expression invoke(Expression left);
}
