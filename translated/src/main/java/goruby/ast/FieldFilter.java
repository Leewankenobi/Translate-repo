package goruby.ast;

/** Controls Fprint output: fields for which apply returns true are printed. */
// go: ast.FieldFilter
@FunctionalInterface
public interface FieldFilter {
    boolean apply(String name, Object value);
}
