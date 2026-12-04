# Development Roadmap

## Goal

Complete the Java-based elevator control system and integrate it with the HMI according to `API.md`.

This is an ungraded introductory assignment. The goal is a working demonstrator, not production-ready software. Keep the implementation simple and build upon the existing code.

## Current State

The following functionality is already implemented:

- Modbus/TCP connection to the elevator simulation.
- Simulation reset.
- Basic door opening and closing methods.
- Makefile for compilation and execution.

The existing code provides the foundation for the following work packages.

## 1. Modbus Communication

**Goal:** Provide methods for reading and writing individual simulation signals.

- [x] Implement methods for reading both door sensors.
- [x] Implement methods for reading the three motor status signals.
- [x] Reuse the existing methods for writing Modbus coils.
- [ ] Verify the signal addresses against the simulation.

Use the existing `ElevatorController.java`, the address notes in `notes/` and the assignment in `docs/`.

**Done when:** All required sensor values can be read independently and the simulation outputs can be controlled.

Status 04.12.: Addresses 80, 81, 82 and coils 0, 12, 13 checked against the simulation. 83 (motor on) stayed false during door movements and 82 (motor ready) is false while the door is open; both probably refer to the elevator drive, not to the door motor. 84 (motor error) has not been seen as true yet.

## 2. Control Logic

**Goal:** Provide simple methods for controlling the elevator door.

- [x] Implement a method for opening the door.
- [x] Implement a method for closing the door.
- [x] Reuse the existing simulation reset functionality.
- [x] Activate the corresponding motor output until the target door sensor is active.
- [x] Use a sensor polling interval of approximately 100 ms.
- [x] Stop the movement when a motor error occurs.
- [x] Prevent simultaneous opening and closing.

Reuse the existing door control methods where possible. Keep the control logic separate from the underlying Modbus communication.

**Done when:** Opening, closing and resetting work independently of the HMI.

Status 04.12.: Tested via VPN with `main status`, `main reset`, `main open` and `main close`. Not tested yet: stopping on a motor error, because no motor error has occurred so far.

## 3. HTTP Server

**Goal:** Allow the HMI to send commands and retrieve sensor values.

- [x] Create an HTTP server listening on port `8080`.
- [x] Implement the POST command endpoints defined in `API.md`.
- [x] Execute control methods asynchronously so that HTTP requests do not block until a movement is completed.
- [x] Implement the GET endpoints for retrieving sensor values.
- [x] Return the HTTP status codes defined in `API.md`.

The HTTP server should call the existing control methods rather than implementing its own control logic.

**Done when:** All commands and sensor values can be accessed using curl or another HTTP client.

Status 04.12.: Implemented in `src/HttpApi.java`, started with `main server`. Tested with curl against a small fake simulation and on 04.12. against the real PLC:

- The five GET paths return `200` and `{"value": ...}`.
- `POST /door/open` and `/door/close` return `202` at once, the movement runs in its own thread. With a motor error they return `409`.
- A command during a movement returns `202` and is ignored, as in the mock.
- `POST /reset` always returns `202`. It stops a running movement first, then resets the simulation.
- Unknown paths return `404`, other methods than GET and POST return `405`.

## 4. HTTP Client

**Goal:** Send sensor feedback to the HMI.

- [x] Create a simple HTTP client.
- [x] Implement a reusable method for sending boolean feedback as defined in `API.md`.
- [x] Detect changes in door and motor sensor values.
- [x] Send feedback whenever a sensor value changes.
- [x] Make the remote HMI address configurable.
- [x] Ensure that failed HTTP requests do not stop the control system.

The HMI listens on port `8081` by default.

**Done when:** The HMI automatically displays sensor changes without requesting each update individually.

Status 04.12.: Implemented in `src/HmiClient.java` and `src/SensorMonitor.java`, started with `main server <hmi-host>` (default `localhost`). Tested against a fake simulation and on 04.12. against the real PLC, both with the fake HMI in `tests/FakeHmi.java`. Not yet tested with the real HMI:

- At start, all five values are sent once. After that, a value is sent only when it changes.
- Every 100 ms the five sensors are read with one Modbus request (`ReadAllSensors()`).
- A failed message is printed and not repeated. The control program keeps running.

## Final Integration

After completing the four work packages:

- [ ] Connect the Java control system to the HMI.
- [ ] Test door opening, closing and simulation reset.
- [ ] Verify that the displayed sensor values match the simulation.
- [ ] Verify communication between two separate computers.
- [ ] Build and run the control system in the target laboratory environment.

## Out of Scope

Unless required to make the demonstrator work, do not implement:

- Complex state machines.
- Command queues.
- Automatic reconnection and retry mechanisms.
- Extensive error recovery.
- Automated test suites.
- Unnecessary frameworks or architectural abstractions.

Open API specification points should be resolved with the HMI developers when necessary.

Keep this roadmap updated as work packages are completed.