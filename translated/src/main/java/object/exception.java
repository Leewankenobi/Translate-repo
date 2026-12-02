package object;

/** Go interface embedding the builtin {@code error}: its method is {@code error()}. */
// go: object.exception
interface exception {
    void setErrorMessage(String msg);

    String error();
}
