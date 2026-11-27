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

        String host = "ea-pc111.ei.htwg-konstanz.de";
        int port = 506;

        ModbusClient MBTCPClient = new ModbusClient(host, port);
        MBTCPClient.Connect();

        MBTCPClient.WriteSingleCoil(0, true);
        Thread.sleep(200);
        MBTCPClient.WriteSingleCoil(0, false);
        return;
    }
}