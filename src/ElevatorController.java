import java.io.IOException;
import java.net.UnknownHostException;

import de.re.easymodbus.exceptions.ModbusException;
import de.re.easymodbus.modbusclient.ModbusClient;

public class ElevatorController {

    String host = "ea-pc111.ei.htwg-konstanz.de";
    int port = 506;

    // Modbus addresses (zero-based offsets, see notes/notes)
    static final int COIL_RESET = 0; // POreset %QX0.0
    static final int COIL_CLOSE_MOTOR = 12; // POdclose %QX1.4
    static final int COIL_OPEN_MOTOR = 13; // POdopen %QX1.5
    static final int INPUT_DOOR_OPENED = 80; // PIs_dopened %IX10.0
    static final int INPUT_DOOR_CLOSED = 81; // PIs_dclosed %IX10.1
    static final int INPUT_MOTOR_READY = 82; // PIm_ready %IX10.2
    static final int INPUT_MOTOR_ON = 83; // PIm_on %IX10.3
    static final int INPUT_MOTOR_ERROR = 84; // PIm_error %IX10.4

    // Time between two sensor reads while the door is moving
    static final int POLL_INTERVAL_MS = 100;

    // Set by a reset from the HMI to stop a running door movement.
    // volatile: the movement runs in another thread and must see the change.
    volatile boolean stopRequested = false;

    ModbusClient MBTCPClient = new ModbusClient(host, port);

    void ConnectToElevator() throws UnknownHostException, IOException {
        MBTCPClient.Connect();
    }

    // ------------------------------------------------------------------
    // Package 1: read and write single signals.
    // Only the methods in this section use MBTCPClient directly.
    // synchronized: several threads share one Modbus connection
    // (HTTP requests and door movement), so only one may use it at a time.
    // ------------------------------------------------------------------

    synchronized boolean ReadInput(int address) throws IOException, ModbusException {
        // Reading function returns array of bool, access element 0
        return MBTCPClient.ReadDiscreteInputs(address, 1)[0];
    }

    boolean IsDoorOpened() throws IOException, ModbusException {
        return ReadInput(INPUT_DOOR_OPENED);
    }

    boolean IsDoorClosed() throws IOException, ModbusException {
        return ReadInput(INPUT_DOOR_CLOSED);
    }

    boolean IsMotorReady() throws IOException, ModbusException {
        return ReadInput(INPUT_MOTOR_READY);
    }

    boolean IsMotorOn() throws IOException, ModbusException {
        return ReadInput(INPUT_MOTOR_ON);
    }

    boolean IsMotorError() throws IOException, ModbusException {
        return ReadInput(INPUT_MOTOR_ERROR);
    }

    // Reads all five sensors (80 to 84) with one Modbus request.
    // Order: door opened, door closed, motor ready, motor on, motor error
    synchronized boolean[] ReadAllSensors() throws IOException, ModbusException {
        return MBTCPClient.ReadDiscreteInputs(INPUT_DOOR_OPENED, 5);
    }

    synchronized void SetOpenMotor(boolean on) throws IOException, ModbusException {
        MBTCPClient.WriteSingleCoil(COIL_OPEN_MOTOR, on);
    }

    synchronized void SetCloseMotor(boolean on) throws IOException, ModbusException {
        MBTCPClient.WriteSingleCoil(COIL_CLOSE_MOTOR, on);
    }

    synchronized void SetReset(boolean on) throws IOException, ModbusException {
        MBTCPClient.WriteSingleCoil(COIL_RESET, on);
    }

    // ------------------------------------------------------------------
    // Package 2: door control.
    // These methods only use the signal methods above.
    // ------------------------------------------------------------------

    void ResetSimulation() throws IOException, ModbusException, InterruptedException {
        // Our motor outputs keep their last value, so switch both off.
        // Otherwise the door could start moving again after the reset.
        SetOpenMotor(false);
        SetCloseMotor(false);

        SetReset(true);
        Thread.sleep(200);
        SetReset(false);
        System.out.println("reset: done");
    }

    void OpenDoors() throws IOException, ModbusException, InterruptedException {
        if (IsMotorError()) {
            System.err.println("open: motor error, send reset first");
            return;
        }
        if (IsDoorOpened()) {
            System.out.println("open: door is already open");
            return;
        }

        // Never run both motors at the same time
        SetCloseMotor(false);
        SetOpenMotor(true);

        while (!IsDoorOpened()) {
            if (stopRequested) {
                SetOpenMotor(false);
                System.out.println("open: stopped by reset");
                return;
            }
            if (IsMotorError()) {
                SetOpenMotor(false);
                System.err.println("open: motor error, door stopped");
                return;
            }
            Thread.sleep(POLL_INTERVAL_MS);
        }

        SetOpenMotor(false);
        System.out.println("open: door is open");
    }

    void CloseDoors() throws IOException, ModbusException, InterruptedException {
        if (IsMotorError()) {
            System.err.println("close: motor error, send reset first");
            return;
        }
        if (IsDoorClosed()) {
            System.out.println("close: door is already closed");
            return;
        }

        // Never run both motors at the same time
        SetOpenMotor(false);
        SetCloseMotor(true);

        while (!IsDoorClosed()) {
            if (stopRequested) {
                SetCloseMotor(false);
                System.out.println("close: stopped by reset");
                return;
            }
            if (IsMotorError()) {
                SetCloseMotor(false);
                System.err.println("close: motor error, door stopped");
                return;
            }
            Thread.sleep(POLL_INTERVAL_MS);
        }

        SetCloseMotor(false);
        System.out.println("close: door is closed");
    }
}
