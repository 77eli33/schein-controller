# Elevator control learning project

We are developing the Java control program one small step at a time.
The current source contains only imports, the class declaration, and
initial configuration definitions. There is no runnable entry point yet.

Our next step is to develop a simple reset function together.

To check that the definitions compile with JDK 9 or newer:

```sh
mkdir -p build/classes
javac --release 8 -d build/classes src/ResetSimulation.java
```

Ground rules are in [AGENTS.md](AGENTS.md). Connection details and observed
Modbus mappings are in [notes/notes](notes/notes).
