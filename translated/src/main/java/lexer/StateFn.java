package lexer;

/** Go named func type without methods: functional interface with single method {@code invoke}. */
// go: lexer.StateFn
@FunctionalInterface
public interface StateFn {
    StateFn invoke(Lexer l);
}
