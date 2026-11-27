# Elevator control demonstrator

The first Java tool sends a reset pulse to the Group E elevator simulation.
It uses standard Java sockets and Modbus function 05 (Write Single Coil),
with no external libraries and no real-time guarantees.

## Build and run

From the project directory, using the installed JDK 20 (or another JDK 9+):

```sh
mkdir -p build/classes
javac --release 8 -d build/classes src/ResetSimulation.java
java -cp build/classes ResetSimulation --help
```

On the lab network or HTWG VPN, send the reset pulse:

```sh
java -cp build/classes ResetSimulation
```

Defaults: `ea-pc111.ei.htwg-konstanz.de:506`, Unit ID `1`, zero-based coil
offset `0`, pulse duration `300 ms`. Java 8 can run the compiled class;
when compiling with JDK 8 itself, omit `--release 8`.

The assignment identifies reset as `POreset AT %QX0.0`. **The user confirmed
that the Java reset program works at coil offset 0.** The Unit ID and pulse
duration are configurable trial defaults, not requirements from the assignment. If Modbux is
successfully reading with a different Unit ID, use that ID here:

```sh
java -cp build/classes ResetSimulation --unit 1 --coil 0 --pulse-ms 300
```

All coil offsets in this program are zero-based wire addresses. A testing
tool using one-based display numbering may label offset 0 as address 1.

The program writes ON, waits approximately 300 ms after acknowledgement,
then writes OFF. It validates the response header and echoed coil/value.
Even if ON fails or its acknowledgement is lost, it attempts OFF using a
fresh TCP connection. It does not automatically retry ON. An acknowledged
write confirms the protocol operation, not the reset's effect: verify in
the [Group E simulation GUI](http://ea-pc111.ei.htwg-konstanz.de:8080/aufzugesimu.htm).

If OFF is not acknowledged, the coil state is unknown. Retry OFF with the
same host, port, Unit ID and coil settings:

```sh
java -cp build/classes ResetSimulation --off-only
```

Abrupt process termination or loss of network connectivity can prevent
OFF from reaching the PLC. Let the short pulse finish normally.

## Local verification

```sh
python3 -m unittest discover -s tests -v
```

The tests compile the Java source and use a local fake Modbus server.
They do not contact or reset the lab simulation.

Protocol reference: [Modbus Application Protocol Specification, section 6.5](https://www.modbus.org/docs/Modbus_Application_Protocol_V1_1b3.pdf).
Lab observations and provisional mappings are recorded in [notes/notes](notes/notes).
