import java.io.IOException;
import java.net.UnknownHostException;

import de.re.easymodbus.exceptions.ModbusException;
import de.re.easymodbus.modbusclient.ModbusClient;

public class ElevatorController {

    String host = "ea-pc111.ei.htwg-konstanz.de";
    int port = 506;

    ModbusClient MBTCPClient = new ModbusClient(host, port);

    void ConnectToElevator() throws UnknownHostException, IOException {
        MBTCPClient.Connect();

    }

    void ResetSimulation() throws IOException, ModbusException, InterruptedException {
        MBTCPClient.WriteSingleCoil(0, true);
        Thread.sleep(200);
        MBTCPClient.WriteSingleCoil(0, false);
        return;
    }

    void OpenDoors() throws IOException, ModbusException, InterruptedException {

        MBTCPClient.WriteSingleCoil(13, true);

        // Reading function returns array of bool, access element 0
        while (!MBTCPClient.ReadDiscreteInputs(80, 1)[0]) {
            System.err.println("entered loop");
        }
        System.err.println("exited loop");
        MBTCPClient.WriteSingleCoil(13, false);
    }

    void CloseDoors() throws IOException, ModbusException, InterruptedException {
        MBTCPClient.WriteSingleCoil(12, true);

        while (!MBTCPClient.ReadDiscreteInputs(81, 1)[0]) {
            System.err.println("entered loop");
        }
        System.err.println("exited loop");
        MBTCPClient.WriteSingleCoil(12, false);
    }
}
