import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

// Package 4: HTTP client that sends sensor values to the HMI, as described in API.md
public class HmiClient {

    static final int HMI_PORT = 8081;

    // Wait at most one second for the HMI, then give up
    static final int TIMEOUT_MS = 1000;

    String host;

    HmiClient(String host) {
        this.host = host;
    }

    // Sends {"value": true} or {"value": false} to one path of the HMI.
    // If this fails, the error is only printed and the program keeps running.
    // There is no retry: the next change is sent normally.
    void SendValue(String path, boolean value) {
        try {
            URL url = new URL("http://" + host + ":" + HMI_PORT + path);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setDoOutput(true); // this request has a body

            byte[] body = ("{\"value\": " + value + "}").getBytes("UTF-8");
            OutputStream out = connection.getOutputStream();
            out.write(body);
            out.close();

            // Sends the request and waits for the answer (the HMI answers 204)
            int status = connection.getResponseCode();
            connection.disconnect();
            System.out.println("feedback " + path + " = " + value + " -> " + status);
        } catch (IOException e) {
            System.out.println("feedback " + path + " = " + value + " failed: " + e.getMessage());
        }
    }
}
