# Task: make the {target} translation compile

The {target} translation in `translated/` does not compile after the code of
one package was translated. The compile errors are below. Fix them so the
whole project compiles, keeping the behaviour of the {source} original (read it
where you need to).

Rules (checked by code):
- Change only the code of the ids listed below: everything from an id's
  `{marker} <id>` (or `{cont_marker} <id>`) marker line to the next marker line, plus
  the imports before the first marker of a file.
- Keep every marker line and every signature the skeleton gives.
- Files without any marker are stand-ins for libraries outside the program;
  you may fill them in the way the real library behaves.
- You cannot create new files (a new file is deleted). Code that the original
  takes from a library goes into an existing stand-in file of that library.
- Never change tests, build files, `CONVENTIONS.md` or the original.

Answer with a short summary of what was wrong and what you changed.
