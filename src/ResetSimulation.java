import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

/** Small blocking Modbus/TCP reset demonstrator; no real-time guarantees. */
public final class ResetSimulation {
    private static final class Options {
        String host = "ea-pc111.ei.htwg-konstanz.de";
        int port = 506;
    }
}
