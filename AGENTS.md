# Agent Instructions

## Project Context

This project is an ungraded introductory assignment for the System Architecture course at HTWG Konstanz.

The goal is to implement a working Java-based elevator control system that communicates with a PLC simulation via Modbus/TCP and with an external HMI via HTTP.

Prioritize functionality, simplicity and readability over production-grade software quality.

## Project Documentation

Before making changes, read:

- `README.md` — project overview and structure.
- `ROADMAP.md` — development tasks and implementation order.
- `API.md` — communication interface between the Control System and HMI.

Additional technical information is available in `docs/` and `notes/`.

## Java Code Style

Write simple Java code suitable for developers with limited Java experience.

- Prefer short, straightforward methods.
- Use descriptive variable and method names.
- Prefer explicit control flow using standard loops and conditions.
- Avoid streams, lambdas, reflection and advanced generics unless necessary.
- Use basic concurrency mechanisms where asynchronous execution is required.
- Avoid unnecessary interfaces, inheritance and abstraction layers.
- Add short comments where the purpose of the code is not immediately obvious.
- Keep all code compatible with Java 8.

Prefer code that is easy to understand and explain over code that is elegant, compact or highly optimized.

## Architecture

Preserve the existing project architecture.

- Build upon the existing implementation.
- Reuse working Modbus functionality whenever possible.
- Keep Modbus communication, control logic and HTTP communication separate.
- Do not introduce additional architectural layers without a concrete reason.
- Do not replace the existing build system.
- Do not introduce frameworks or external dependencies without approval.
- Do not refactor unrelated code.
- Do not modify the API specification without agreement from the HMI developers.

## Implementation Workflow

- Follow the work packages in `ROADMAP.md`.
- Focus on one work package at a time.
- Make only changes relevant to the current task.
- Compile the project after making changes.
- Perform simple functional tests where possible.
- Update the roadmap when tasks are completed.
- Clearly communicate assumptions, unresolved issues and untested functionality.

Do not implement additional features unless explicitly requested.

## Implementation Priorities

In order of importance:

1. Correct functionality.
2. Compatibility with the existing API.
3. Simple and understandable code.
4. Minimal implementation effort.

Production-grade reliability, extensive error recovery, performance optimization and comprehensive automated testing are not required.

If several implementations are possible, prefer the simplest one that satisfies the requirements.