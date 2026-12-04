import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

// Test helper, not part of the control program.
// Stands in for the HMI: listens on port 8081, prints every message
// the control program sends and answers 204, as the real HMI does.
public class FakeHmi implements HttpHandler {

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", 8081), 0);
        server.createContext("/", new FakeHmi());
        server.start();
        System.out.println("fake HMI listening on port 8081");
    }

    public void handle(HttpExchange exchange) throws IOException {
        // Read the whole request body, e.g. {"value": true}
        InputStream in = exchange.getRequestBody();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        int b = in.read();
        while (b != -1) {
            body.write(b);
            b = in.read();
        }

        System.out.println(exchange.getRequestMethod() + " "
                + exchange.getRequestURI().getPath() + " " + body.toString("UTF-8"));
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
    }
}
