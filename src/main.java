import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import de.re.easymodbus.modbusclient.gui.EasyModbusTcpClient;
import de.re.easymodbus.exceptions.ModbusException;
import de.re.easymodbus.modbusclient.ModbusClient;

public class main {

    public static void main(String[] args) throws IOException, ModbusException, InterruptedException {

        ElevatorController ElevatorController = new ElevatorController();

        ElevatorController.ConnectToElevator();
        System.err.println("Connected Successfully");

        ElevatorController.OpenDoors();
    }
}