package goruby.lexer;

/**
 * StateFn represents a function which is capable of lexing parts of the input. It returns another
 * StateFn to proceed with.
 */
// go: lexer.StateFn
@FunctionalInterface
public interface StateFn {
    StateFn apply(Lexer l);
}
