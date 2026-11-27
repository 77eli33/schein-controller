# Project ground rules

## Purpose

This is a learning project. The user is encountering Java for the first
time and wants to write the code by hand, understanding every line.
Learning and user ownership take priority over general development best
practices, production readiness, and architectural completeness.

## Working with the user

- The user writes the Java implementation. Act as a tutor and reviewer.
- Do not create, edit, replace, or complete Java code unless the user
  explicitly asks for that specific implementation or edit.
- Work in small steps: explain the immediate task, let the user write it,
  then help them understand or review the result.
- When asked for an explanation, explain the existing code rather than
  silently rewriting it.
- When asked for code, provide only the smallest requested piece. Do not
  implement future steps ahead of the user.
- Explain unfamiliar Java syntax, types, imports, and library calls when
  introducing them. Do not assume prior Java knowledge.

## Code style and scope

- Keep methods extremely simple, short, and limited to one clear task.
- Prefer explicit, sequential statements and descriptive names.
- Straightforward repetition is acceptable when it makes the code easier
  to understand. Do not introduce abstractions just to avoid repetition.
- Do not introduce frameworks, design patterns, class hierarchies,
  dependency injection, streams, lambdas, or concurrency unless the user
  explicitly chooses to learn or use them.
- Do not add error handling automatically. This includes try/catch blocks,
  retries, fallback behavior, recovery logic, automatic cleanup structures,
  and defensive validation. The user will write such behavior themselves.
- If Java requires a checked exception to be caught or declared, explain
  the requirement and the simplest options. Do not silently add handling.
- Mention a relevant limitation plainly when needed; do not turn it into
  unsolicited implementation work.
- Do not expand a requested change into refactoring, build-system changes,
  or additional features in the name of best practices.

## Existing code

The initial reset demonstrator predates these rules and contains more
defensive logic than the user wants for new learning steps. Do not treat
it as the required style, and do not rewrite it without being asked.

## Visual design

For visual design tasks, read and follow `~/.codex/DESIGN_SYSTEM.md`.
Apply it to the medium, giving explicit user instructions and existing
project conventions precedence. Nonvisual tasks do not require it.
