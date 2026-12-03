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
│   └── ElevatorController.java
├── lib/
│   └── EasyModbusJava.jar
├── docs/
├── notes/
└── tests/
```

| File / Directory | Description |
|---|---|
| `src/main.java` | Application entry point |
| `src/ElevatorController.java` | Existing Modbus communication and basic door control |
| `lib/` | External Java libraries |
| `docs/` | Original assignment and supporting documentation |
| `notes/` | Modbus addresses and technical observations |
| `tests/` | Reserved for testing |
| `Makefile` | Build and execution commands |
| `ROADMAP.md` | Remaining development tasks |
| `API.md` | HTTP communication specification |
| `AGENTS.md` | Instructions for AI coding agents |

## Requirements

- JDK 9 or newer for the current build process.
- Java 8-compatible source code and bytecode.
- GNU Make.
- Access to the HTWG laboratory network or VPN.

The required EasyModbus library is already included in `lib/`. Maven and Gradle are not required.

## Build and Run

Compile the application:

```bash
make build
```

Connect to the simulation and open the door:

```bash
make run
```

Reset the simulation:

```bash
make run reset
```

Currently, any additional application argument triggers a simulation reset.

The current entry point is intended for testing the existing functionality. It will need to be extended to run the complete control system continuously.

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

Refer to `notes/` and the original assignment in `docs/` for additional information. Motor signal mappings still require practical verification.

## HMI Communication

The Control System and HMI communicate bidirectionally via HTTP and JSON.

| Component | Default port |
|---|---:|
| Control System | 8080 |
| HMI | 8081 |

The Control System receives commands and state requests through its HTTP server. It sends sensor feedback to the HMI through its HTTP client.

The complete interface specification is available in `API.md`.

## Development Status

### Implemented

- Modbus/TCP connection.
- Simulation reset.
- Basic door opening and closing methods.
- Basic command-line execution.

### Planned

- Independent sensor reading methods.
- Dedicated door control logic.
- HTTP server for commands and state retrieval.
- HTTP client for sensor feedback.
- Integration with the HMI.

## Development

Follow the work packages in `ROADMAP.md` in the specified order.

Preserve the existing functionality and keep new implementations simple. This is an ungraded introductory assignment, and production-grade software quality is not required.

When using an AI coding agent, follow the instructions in `AGENTS.md`.

## Deployment

The intended deployment environment is the Raspberry Pi in the automation laboratory using JamaicaVM.

The assignment also describes an alternative deployment using a Java 8 JAR on `ea-pc165`.

Development and initial functional testing can be performed locally before deploying the complete application.