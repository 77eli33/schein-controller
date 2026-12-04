import java.io.IOException;

import de.re.easymodbus.exceptions.ModbusException;

public class main {

    public static void main(String[] args) throws IOException, ModbusException, InterruptedException {

        ElevatorController controller = new ElevatorController();

        controller.ConnectToElevator();
        System.out.println("Connected Successfully");

        // server [hmi-host]: normal operation with the HMI (packages 3 and 4).
        // hmi-host is the computer the HMI runs on, default localhost.
        // Test commands to try the control without the HMI:
        // open, close, reset or status (status is the default)
        String command = "status";
        if (args.length > 0) {
            command = args[0];
        }

        if (command.equals("server")) {
            String hmiHost = "localhost";
            if (args.length > 1) {
                hmiHost = args[1];
            }

            PrintStatus(controller);
            HttpApi api = new HttpApi(controller);
            api.Start();

            System.out.println("sending sensor changes to " + hmiHost + ":" + HmiClient.HMI_PORT);
            HmiClient hmi = new HmiClient(hmiHost);
            SensorMonitor monitor = new SensorMonitor(controller, hmi);
            monitor.Run(); // runs until the program is stopped with Ctrl+C
            return;
        }

        if (command.equals("open")) {
            controller.OpenDoors();
        } else if (command.equals("close")) {
            controller.CloseDoors();
        } else if (command.equals("reset")) {
            controller.ResetSimulation();
        } else if (!command.equals("status")) {
            System.err.println("unknown command: " + command);
            System.err.println("use: server [hmi-host], open, close, reset or status");
        }

        PrintStatus(controller);
    }

    // Prints all five sensor values, to compare them with the web visualisation
    static void PrintStatus(ElevatorController controller) throws IOException, ModbusException {
        System.out.println("door opened:  " + controller.IsDoorOpened());
        System.out.println("door closed:  " + controller.IsDoorClosed());
        System.out.println("motor ready:  " + controller.IsMotorReady());
        System.out.println("motor on:     " + controller.IsMotorOn());
        System.out.println("motor error:  " + controller.IsMotorError());
    }
}
