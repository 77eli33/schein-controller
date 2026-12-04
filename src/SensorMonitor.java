import java.io.IOException;

import de.re.easymodbus.exceptions.ModbusException;

// Package 4: reads the five sensors every 100 ms and sends every change to the HMI
public class SensorMonitor {

    // HMI paths, in the same order as ElevatorController.ReadAllSensors()
    static final String[] PATHS = {
            "/door/is_opened",
            "/door/is_closed",
            "/motor/is_ready",
            "/motor/is_on",
            "/motor/has_error"
    };

    ElevatorController controller;
    HmiClient hmi;

    // The values of the last check. null at the start, so that the
    // first check sends all five values once.
    boolean[] lastValues = null;

    SensorMonitor(ElevatorController controller, HmiClient hmi) {
        this.controller = controller;
        this.hmi = hmi;
    }

    // Runs forever
    void Run() throws InterruptedException {
        while (true) {
            try {
                CheckOnce();
            } catch (IOException e) {
                System.err.println("monitor: reading the sensors failed: " + e);
            } catch (ModbusException e) {
                System.err.println("monitor: reading the sensors failed: " + e);
            }
            Thread.sleep(ElevatorController.POLL_INTERVAL_MS);
        }
    }

    // Reads the sensors once and sends the values that have changed
    void CheckOnce() throws IOException, ModbusException {
        boolean[] values = controller.ReadAllSensors();

        for (int i = 0; i < PATHS.length; i++) {
            if (lastValues == null || values[i] != lastValues[i]) {
                hmi.SendValue(PATHS[i], values[i]);
            }
        }

        lastValues = values;
    }
}
