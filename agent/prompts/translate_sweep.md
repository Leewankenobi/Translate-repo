# Task: replace the remaining stubs in one {target} file

The {target} translation in `translated/` is complete except for one file that
still has `TODO:` stubs (below). These stubs stand for code outside the
original project itself, for example a third-party library the original uses.
Read how the translation uses this file, then replace every stub with a small,
working {target} implementation of what the callers need, preferring
{target}'s standard library. Follow `translated/CONVENTIONS.md`.

Rules (checked by code): change only this file; no `TODO:` stubs left in it; the
project must compile; never change tests, build files, `CONVENTIONS.md` or the
original.

Answer with a short summary of what you implemented.
