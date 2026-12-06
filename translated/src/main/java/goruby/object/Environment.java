package goruby.object;

import java.util.*;

/** Holds Ruby objects referenced by strings. */
// go: object.Environment
public interface Environment {
    Optional<RubyObject> get(String key);

    Map<String, RubyObject> getAll();

    RubyObject set(String key, RubyObject object);

    RubyObject unset(String key);

    RubyObject setGlobal(String name, RubyObject val);

    Environment outer();

    Environment clone();
}
