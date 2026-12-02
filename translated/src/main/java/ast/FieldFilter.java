package ast;

/** Go named func type without methods: a functional interface; reflect.Value maps to the plain field value ({@code null} = nil). */
// go: ast.FieldFilter
@FunctionalInterface
public interface FieldFilter {
    boolean invoke(String name, Object value);
}
