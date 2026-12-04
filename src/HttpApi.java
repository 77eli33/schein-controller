import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

// Package 3: HTTP server for the HMI, as described in API.md.
// It only receives requests and calls the methods of ElevatorController.
public class HttpApi implements HttpHandler {

    static final int PORT = 8080;

    ElevatorController controller;

    // The thread of the current door movement, or null if none was started yet
    Thread movementThread = null;

    HttpApi(ElevatorController controller) {
        this.controller = controller;
    }

    void Start() throws IOException {
        // 0.0.0.0: accept requests from every computer, not only from this one
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", PORT), 0);
        // All paths go to the method handle() below
        server.createContext("/", this);
        server.start();
        System.out.println("HTTP server listening on port " + PORT);
    }

    // Called by the HttpServer for every request
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        System.out.println("request: " + method + " " + path);

        try {
            if (method.equals("GET")) {
                HandleGet(exchange, path);
            } else if (method.equals("POST")) {
                HandlePost(exchange, path);
            } else {
                SendStatus(exchange, 405); // method not allowed
            }
        } catch (Exception e) {
            // For example: the Modbus connection is lost
            System.err.println("request failed: " + e);
            SendStatus(exchange, 500);
        }
    }

    // GET: return the current value of one sensor
    void HandleGet(HttpExchange exchange, String path) throws Exception {
        if (path.equals("/door/is_opened")) {
            SendValue(exchange, controller.IsDoorOpened());
        } else if (path.equals("/door/is_closed")) {
            SendValue(exchange, controller.IsDoorClosed());
        } else if (path.equals("/motor/is_ready")) {
            SendValue(exchange, controller.IsMotorReady());
        } else if (path.equals("/motor/is_on")) {
            SendValue(exchange, controller.IsMotorOn());
        } else if (path.equals("/motor/has_error")) {
            SendValue(exchange, controller.IsMotorError());
        } else {
            SendStatus(exchange, 404); // unknown path
        }
    }

    // POST: execute a command
    void HandlePost(HttpExchange exchange, String path) throws Exception {
        if (path.equals("/door/open")) {
            HandleDoorCommand(exchange, "open");
        } else if (path.equals("/door/close")) {
            HandleDoorCommand(exchange, "close");
        } else if (path.equals("/reset")) {
            Reset();
            SendStatus(exchange, 202);
        } else {
            SendStatus(exchange, 404); // unknown path
        }
    }

    void HandleDoorCommand(HttpExchange exchange, String command) throws Exception {
        if (controller.IsMotorError()) {
            System.out.println(command + ": rejected, motor error");
            SendStatus(exchange, 409); // rejected: reset first
            return;
        }
        StartMovement(command);
        SendStatus(exchange, 202); // accepted, the movement runs in the background
    }

    // Starts OpenDoors() or CloseDoors() in its own thread,
    // so that the HTTP answer does not wait until the door has moved.
    synchronized void StartMovement(final String command) {
        // While a movement is running, new commands are accepted but ignored
        if (movementThread != null && movementThread.isAlive()) {
            System.out.println(command + ": ignored, door is still moving");
            return;
        }

        // Runnable: the code that the new thread executes (in run())
        movementThread = new Thread(new Runnable() {
            public void run() {
                try {
                    if (command.equals("open")) {
                        controller.OpenDoors();
                    } else {
                        controller.CloseDoors();
                    }
                } catch (Exception e) {
                    // run() may not throw checked exceptions, so they end here
                    System.err.println(command + " failed: " + e);
                }
            }
        });
        movementThread.start();
    }

    // Stops a running movement, then resets the simulation
    synchronized void Reset() throws Exception {
        controller.stopRequested = true;
        if (movementThread != null) {
            // Wait until the movement loop has noticed the stop (about 100 ms)
            movementThread.join();
        }
        controller.stopRequested = false;
        controller.ResetSimulation();
    }

    // Sends {"value": true} or {"value": false} with status 200
    void SendValue(HttpExchange exchange, boolean value) throws IOException {
        String json = "{\"value\": " + value + "}";
        byte[] body = json.getBytes("UTF-8");
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, body.length);
        OutputStream out = exchange.getResponseBody();
        out.write(body);
        out.close();
    }

    // Sends only a status code, without a body (-1 means: no body)
    void SendStatus(HttpExchange exchange, int status) throws IOException {
        exchange.sendResponseHeaders(status, -1);
        exchange.close();
    }
}
