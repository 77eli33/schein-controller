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
        int unit = 1;
        int coil = 0;
        int pulseMs = 300;
        int timeoutMs = 2000;
        boolean offOnly;
    }

    public static void main(String[] args) {
        for (String arg : args) {
            if ("--help".equals(arg)) {
                usage();
                return;
            }
        }
        final Options options;
        try {
            options = parse(args);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            usage();
            System.exit(2);
            return;
        }
        System.out.printf("Modbus TCP %s:%d, unit %d, zero-based coil offset %d%n",
                options.host, options.port, options.unit, options.coil);
        System.out.println("Coil 0 is a candidate for POreset (%QX0.0), not a verified lab mapping.");
        try {
            if (options.offOnly) {
                writeCoil(options, false, 1);
            } else {
                pulse(options);
            }
            System.out.println("OFF acknowledged. Check the simulation GUI to confirm reset.");
        } catch (Exception e) {
            System.err.println("Reset command failed: " + e);
            for (Throwable suppressed : e.getSuppressed()) {
                System.err.println("Reset release also failed: " + suppressed);
            }
            System.exit(1);
        }
    }

    private static void pulse(Options options) throws IOException, InterruptedException {
        Exception failure = null;
        try {
            writeCoil(options, true, 1);
            System.out.printf("ON acknowledged; holding for approximately %d ms.%n", options.pulseMs);
            Thread.sleep(options.pulseMs);
        } catch (IOException | InterruptedException e) {
            failure = e;
            throw e;
        } finally {
            // A lost reply does not prove ON was rejected. Always attempt OFF,
            // using a fresh connection so a damaged response cannot desynchronize it.
            try {
                writeCoil(options, false, 2);
            } catch (IOException releaseError) {
                System.err.println("OFF was not acknowledged; reset coil state is UNKNOWN.");
                System.err.println("Retry with the same connection options and --off-only.");
                if (failure != null) {
                    failure.addSuppressed(releaseError);
                } else {
                    throw releaseError;
                }
            }
        }
    }

    private static void writeCoil(Options options, boolean on, int transaction) throws IOException {
        int value = on ? 0xFF00 : 0x0000;
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(options.host, options.port), options.timeoutMs);
            socket.setSoTimeout(options.timeoutMs);
            DataOutputStream output = new DataOutputStream(socket.getOutputStream());
            DataInputStream input = new DataInputStream(socket.getInputStream());

            // MBAP header: transaction, protocol (0), length (unit + 5-byte PDU), unit.
            output.writeShort(transaction);
            output.writeShort(0);
            output.writeShort(6);
            output.writeByte(options.unit);
            output.writeByte(5); // Write Single Coil
            output.writeShort(options.coil);
            output.writeShort(value);
            output.flush();

            int replyTransaction = input.readUnsignedShort();
            int protocol = input.readUnsignedShort();
            int length = input.readUnsignedShort();
            int unit = input.readUnsignedByte();
            if (replyTransaction != transaction || protocol != 0 || unit != options.unit) {
                throw new IOException("Unexpected Modbus response header");
            }
            if (length < 2 || length > 254) {
                throw new IOException("Invalid Modbus response length: " + length);
            }
            byte[] pdu = new byte[length - 1];
            input.readFully(pdu);
            int function = pdu[0] & 0xFF;
            if (function == 0x85 && pdu.length == 2) {
                int code = pdu[1] & 0xFF;
                throw new IOException("Modbus exception " + code + " (" + exceptionName(code) + ")");
            }
            if (function != 5 || pdu.length != 5
                    || unsignedShort(pdu, 1) != options.coil
                    || unsignedShort(pdu, 3) != value) {
                throw new IOException("Response did not echo the requested coil and value");
            }
        }
    }

    private static int unsignedShort(byte[] bytes, int offset) {
        return ((bytes[offset] & 0xFF) << 8) | (bytes[offset + 1] & 0xFF);
    }

    private static String exceptionName(int code) {
        switch (code) {
            case 1: return "illegal function";
            case 2: return "illegal data address";
            case 3: return "illegal data value";
            case 4: return "server device failure";
            case 6: return "server device busy";
            case 10: return "gateway path unavailable";
            case 11: return "gateway target failed to respond";
            default: return "see Modbus exception specification";
        }
    }

    private static Options parse(String[] args) {
        Options options = new Options();
        for (int i = 0; i < args.length; i++) {
            String flag = args[i];
            if ("--off-only".equals(flag)) {
                options.offOnly = true;
                continue;
            }
            if (i + 1 >= args.length) {
                throw new IllegalArgumentException("Missing value for " + flag);
            }
            String value = args[++i];
            switch (flag) {
                case "--host":
                    if (value.trim().isEmpty()) throw new IllegalArgumentException("Host is empty");
                    options.host = value;
                    break;
                case "--port": options.port = number(flag, value, 1, 65535); break;
                case "--unit": options.unit = number(flag, value, 0, 255); break;
                case "--coil": options.coil = number(flag, value, 0, 65535); break;
                case "--pulse-ms": options.pulseMs = number(flag, value, 1, 60000); break;
                case "--timeout-ms": options.timeoutMs = number(flag, value, 1, 60000); break;
                default: throw new IllegalArgumentException("Unknown option " + flag);
            }
        }
        return options;
    }

    private static int number(String flag, String text, int min, int max) {
        try {
            int value = Integer.parseInt(text);
            if (value >= min && value <= max) return value;
        } catch (NumberFormatException ignored) {
            // Report the permitted range for both invalid text and out-of-range numbers.
        }
        throw new IllegalArgumentException(flag + " must be an integer in " + min + ".." + max);
    }

    private static void usage() {
        System.out.println("Usage: java -cp build/classes ResetSimulation [options]");
        System.out.println("  --host HOST       default ea-pc111.ei.htwg-konstanz.de");
        System.out.println("  --port PORT       default 506 (Group E)");
        System.out.println("  --unit ID         default 1 (not specified by the assignment)");
        System.out.println("  --coil OFFSET     default 0 (zero-based; mapping unverified)");
        System.out.println("  --pulse-ms MS     default 300 (trial duration; not specified by assignment)");
        System.out.println("  --timeout-ms MS   default 2000 for connect/read operations");
        System.out.println("  --off-only        write OFF only, for releasing reset");
        System.out.println("  --help            show usage without connecting");
    }
}
