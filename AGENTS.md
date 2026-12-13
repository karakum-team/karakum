# Code conventions

- Separate logical blocks of code with an empty line.
- Use imports instead of fully qualified names, with aliases for naming conflicts.
- Use multiline strings with stripped indentation for multiline text.
- Use named arguments for literal values passed to constructors and functions, except for value-class constructors.
- Prefer a flat code structure:
  - Use private top-level functions instead of local functions.
  - Avoid more than two levels of nested braces or parentheses on one line.
  - Put each call in a fluent API chain on a separate line.
