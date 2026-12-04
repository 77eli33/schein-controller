# Elevator Control System

Java-based elevator control system developed as part of the introductory System Architecture assignment at HTWG Konstanz.

The control system communicates with a PLC-based elevator simulation via Modbus/TCP and provides an HTTP interface for an external Human Machine Interface (HMI).

## System Architecture

```text
HMI (Rust)
    |
    | HTTP / JSON
    |
Control System (Java)
    |
    | Modbus/TCP
    |
Elevator Simulation (PLC)
```

The Java application is responsible for controlling the simulation, processing commands from the HMI and providing sensor feedback.

## Project Structure

```text
schein/
├── README.md
├── ROADMAP.md
├── AGENTS.md
├── API.md
├── Makefile
├── src/
│   ├── main.java
│   ├── ElevatorController.java
│   ├── HttpApi.java
│   ├── HmiClient.java
│   └── SensorMonitor.java
├── lib/
│   └── EasyModbusJava.jar
├── docs/
├── notes/
└── tests/
    └── FakeHmi.java
```

| File / Directory | Description |
|---|---|
| `src/main.java` | Application entry point |
| `src/ElevatorController.java` | Modbus signals (package 1) and door control (package 2) |
| `src/HttpApi.java` | HTTP server for commands and state requests from the HMI (package 3) |
| `src/HmiClient.java` | HTTP client that sends sensor feedback to the HMI (package 4) |
| `src/SensorMonitor.java` | Reads the sensors every 100 ms and reports changes (package 4) |
| `lib/` | External Java libraries |
| `docs/` | Original assignment and supporting documentation |
| `notes/` | Modbus addresses and technical observations |
| `tests/FakeHmi.java` | Test helper that stands in for the HMI (not part of the control system) |
| `Makefile` | Build and execution commands |
| `ROADMAP.md` | Remaining development tasks |
| `API.md` | HTTP communication specification |
| `PROJEKT_KONTEXT.md` | Decisions, status and open questions of the control team (German) |
| `CODE_ERKLAERT.md` | Guide through the code for the control team (German) |
| `manifest.txt` | Main class and class path for the runnable JAR |
| `AGENTS.md` | Instructions for AI coding agents |

## Requirements

- JDK 9 or newer for the current build process.
- Java 8-compatible source code and bytecode.
- GNU Make (Linux, macOS). On Windows the commands below are used instead.
- Access to the HTWG laboratory network or VPN.

The required EasyModbus library is already included in `lib/`. Maven and Gradle are not required.

## Build and Run

The program takes a command as its first argument:

| Command | Effect |
|---|---|
| `server [hmi-host]` | Normal operation: HTTP server on port 8080 and sensor feedback to the HMI on `hmi-host:8081` (default `localhost`). Runs until stopped with Ctrl+C. |
| `status` (default) | Prints the five sensor values |
| `open` | Opens the door |
| `close` | Closes the door |
| `reset` | Switches both door motors off and resets the simulation |

### Linux and macOS

```bash
make build
make run server
make run server 192.168.0.10
make run status
```

### Windows (cmd or PowerShell)

```bat
mkdir build\classes
javac --release 8 -cp lib\EasyModbusJava.jar -d build\classes src\*.java
java -cp "build\classes;lib\EasyModbusJava.jar" main server
```

The three warnings about the obsolete release 8 are expected. In PowerShell, use `curl.exe` instead of `curl`.

### Runnable JAR (for the laboratory computer ea-pc165)

Linux and macOS: `make jar`. Windows:

```bat
mkdir build\deploy\lib
copy lib\EasyModbusJava.jar build\deploy\lib\
jar cfm build\deploy\aufzug.jar manifest.txt -C build\classes .
java -jar build\deploy\aufzug.jar status
```

Copy the whole folder `build/deploy` (the JAR and its `lib` folder) to the target computer and start it there with `java -jar aufzug.jar server <hmi-host>`. Java 8 or newer is required.

### Testing without the HMI

Start the fake HMI, then the control system, then send commands:

```bat
mkdir build\test
javac --release 8 -d build\test tests\FakeHmi.java
java -cp build\test FakeHmi
```

```bash
curl -i http://localhost:8080/door/is_closed
curl -i -X POST http://localhost:8080/door/open
curl -i -X POST http://localhost:8080/door/close
curl -i -X POST http://localhost:8080/reset
```

The fake HMI prints every feedback message it receives and answers `204 No Content`.

## Elevator Simulation

The project uses the simulation assigned to Group E.

| Parameter | Value |
|---|---|
| Host | `ea-pc111.ei.htwg-konstanz.de` |
| Modbus port | `506` |
| Protocol | Modbus/TCP |
| Target refresh interval | Approximately 100 ms |

Web interfaces:

- [Simulation visualization](http://ea-pc111.ei.htwg-konstanz.de:8080/aufzugesimu.htm)
- [Control visualization](http://ea-pc111.ei.htwg-konstanz.de:8080/aufzugectrl.htm)

### Modbus Addresses

The following addresses are zero-based Modbus offsets.

| Signal | Type | Address |
|---|---|---:|
| Simulation reset | Coil | 0 |
| Close door | Coil | 12 |
| Open door | Coil | 13 |
| Door opened | Discrete input | 80 |
| Door closed | Discrete input | 81 |
| Motor ready | Discrete input | 82 |
| Motor running | Discrete input | 83 |
| Motor error | Discrete input | 84 |

Refer to `notes/` and the original assignment in `docs/` for additional information. Addresses 0, 12, 13 and 80 to 82 are verified. Motor running (83) stayed false during door movements and motor ready (82) is false while the door is open; both probably refer to the elevator drive, not to the door motor. Motor error (84) has not been observed yet.

## HMI Communication

The Control System and HMI communicate bidirectionally via HTTP and JSON.

| Component | Default port |
|---|---:|
| Control System | 8080 |
| HMI | 8081 |

The Control System receives commands and state requests through its HTTP server. It sends sensor feedback to the HMI through its HTTP client.

The complete interface specification is available in `API.md`.

## Development Status

All four work packages in `ROADMAP.md` are implemented and were tested on 04.12. against the real simulation via VPN, with curl and the fake HMI.

Open:

- Test with the real HMI, on two separate computers.
- Stopping on a motor error is implemented but untested, because no motor error has occurred so far.
- Deployment on the laboratory target (see below).

## Development

Follow the work packages in `ROADMAP.md` in the specified order.

Preserve the existing functionality and keep new implementations simple. This is an ungraded introductory assignment, and production-grade software quality is not required.

When using an AI coding agent, follow the instructions in `AGENTS.md`.

## Deployment

The intended deployment environment is the Raspberry Pi in the automation laboratory using JamaicaVM.

The assignment also describes an alternative deployment using a Java 8 JAR on `ea-pc165`.

Development and initial functional testing can be performed locally before deploying the complete application.