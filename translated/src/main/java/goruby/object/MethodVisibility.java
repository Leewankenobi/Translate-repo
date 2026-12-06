package goruby.object;

/** Visibility of a method. */
// go: object.visibility
// (no separate counterpart: Go's `type visibility int` is the base of MethodVisibility, which is this enum)
// go: object.MethodVisibility
public enum MethodVisibility {
    // go: object.PUBLIC_METHOD
    PUBLIC_METHOD,
    // go: object.PROTECTED_METHOD
    PROTECTED_METHOD,
    // go: object.PRIVATE_METHOD
    PRIVATE_METHOD
}
