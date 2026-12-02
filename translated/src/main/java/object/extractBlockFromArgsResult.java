package object;

import java.util.List;

/** Result of {@code extractBlockFromArgs}: (block, remaining args, ok); Go callers read all three even when ok is false. */
record extractBlockFromArgsResult(Proc v0, List<RubyObject> v1, boolean v2) {
}
