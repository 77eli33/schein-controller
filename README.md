# Elevator control learning project

We are developing the Java control program for a simulated elevator door
one small step at a time. It talks to the PLC simulation on ea-pc111 via
Modbus/TCP. The HMI is a separate Rust project of the other team; both
programs will talk to each other over HTTP.

## Current state

- `src/main.java`: entry point (class `main`). Connects to the PLC and
  opens the door, then the program ends.
- `src/ElevatorController.java`: Modbus functions `ConnectToElevator()`,
  `ResetSimulation()` (not called yet) and `OpenDoors()`.
- `lib/EasyModbusJava.jar`: Modbus library.

Running the program needs access to the PLC (lab network or HTWG VPN).

## Build and run

Needs JDK 9 or newer (compiled with `--release 8`, so only Java 8
language features and APIs are allowed).

```sh
make build
make run
```

Extra words after `make run` are passed to the program as arguments
(not used yet).

## Next step

A2 in the plan: close the door (coil 12) and check it in the web
visualisation. The full plan is in section 9 of
[PROJEKT_KONTEXT.md](PROJEKT_KONTEXT.md).

## More information

- Ground rules: [AGENTS.md](AGENTS.md)
- Task, team, API and plan: [PROJEKT_KONTEXT.md](PROJEKT_KONTEXT.md)
- Connection details and Modbus mappings: [notes/notes](notes/notes),
  [notes/modbus-addresses.txt](notes/modbus-addresses.txt)
