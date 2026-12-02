package object;

import java.util.Map;
import java.util.Optional;

/** Environment holds Ruby object referenced by strings. */
// go: object.Environment
public interface Environment {
    /** Get returns the RubyObject found for this key; empty if it is not found. */
    Optional<RubyObject> get(String key);

    /** GetAll returns all values for the current env as a map of string to RubyObject. */
    Map<String, RubyObject> getAll();

    /** Set sets the RubyObject for the given key, overriding an existing one. */
    RubyObject set(String key, RubyObject object);

    /** Unset removes the entry for the given key. It returns the removed entry. */
    RubyObject unset(String key);

    /** SetGlobal sets val under name at the root of the environment. */
    RubyObject setGlobal(String name, RubyObject val);

    /** Outer returns the parent environment. */
    Environment outer();

    /** Clone returns a shallow copy of the environment; its outer env is not set (null). */
    Environment clone();
}
