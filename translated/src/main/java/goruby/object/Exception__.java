package goruby.object;

/** An exception that can get its message set; every Go error type here implements it. */
// go: object.exception
interface Exception__ {
    void setErrorMessage(String message);

    /** Go's error.Error(). */
    String getMessage();
}
