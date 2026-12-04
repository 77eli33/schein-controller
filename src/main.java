import java.io.IOException;

import de.re.easymodbus.exceptions.ModbusException;

public class main {

    public static void main(String[] args) throws IOException, ModbusException, InterruptedException {

        ElevatorController controller = new ElevatorController();

        controller.ConnectToElevator();
        System.out.println("Connected Successfully");

        // server: start the HTTP server for the HMI (package 3)
        // Test commands to try the control without the HMI:
        // open, close, reset or status (status is the default)
        String command = "status";
        if (args.length > 0) {
            command = args[0];
        }

        if (command.equals("server")) {
            PrintStatus(controller);
            HttpApi api = new HttpApi(controller);
            api.Start();
            // main ends here, but the HTTP server keeps the program running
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
            System.err.println("use: server, open, close, reset or status");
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
