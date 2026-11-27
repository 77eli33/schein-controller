"""Protocol-level checks against a loopback server; never use the lab PLC."""
from pathlib import Path
import socket
import struct
import subprocess
import threading
import unittest


ROOT = Path(__file__).resolve().parents[1]


def receive_exact(connection, size):
    data = b""
    while len(data) < size:
        chunk = connection.recv(size - len(data))
        if not chunk:
            raise EOFError("Incomplete request")
        data += chunk
    return data


class ResetSimulationTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        (ROOT / "build/classes").mkdir(parents=True, exist_ok=True)
        subprocess.run(
            ["javac", "--release", "8", "-d", "build/classes", "src/ResetSimulation.java"],
            cwd=ROOT, check=True, capture_output=True, text=True,
        )

    def invoke(self, *options):
        return subprocess.run(
            ["java", "-cp", "build/classes", "ResetSimulation", *options],
            cwd=ROOT, capture_output=True, text=True, timeout=10,
        )

    def with_server(self, responses, *options):
        requests = []
        errors = []
        with socket.socket() as server:
            server.bind(("127.0.0.1", 0))
            server.listen()
            server.settimeout(4)

            def serve():
                try:
                    for response in responses:
                        connection, _ = server.accept()
                        with connection:
                            connection.settimeout(2)
                            request = receive_exact(connection, 12)
                            fields = struct.unpack(">HHHBBHH", request)
                            requests.append(fields)
                            transaction, protocol, length, unit, function, coil, value = fields
                            if response == "drop":
                                continue  # A write may have happened even though no reply arrives.
                            if response == "exception":
                                reply = struct.pack(">HHHBBB", transaction, 0, 3, unit, 0x85, 2)
                            elif response == "wrong-transaction":
                                reply = struct.pack(">H", transaction + 1) + request[2:]
                            elif response == "wrong-echo":
                                reply = request[:10] + struct.pack(">H", value ^ 0xFF00)
                            else:
                                reply = request
                            # TCP reads must handle responses split across packets.
                            connection.sendall(reply[:3])
                            connection.sendall(reply[3:])
                except Exception as error:
                    errors.append(error)

            worker = threading.Thread(target=serve, daemon=True)
            worker.start()
            result = self.invoke(
                "--host", "127.0.0.1", "--port", str(server.getsockname()[1]),
                "--unit", "7", "--coil", "19", "--pulse-ms", "10",
                "--timeout-ms", "500", *options,
            )
            worker.join(timeout=5)
            self.assertFalse(worker.is_alive(), "Fake server did not complete")
        self.assertEqual(errors, [])
        for transaction, protocol, length, unit, function, coil, value in requests:
            self.assertEqual((protocol, length, unit, function, coil), (0, 6, 7, 5, 19))
        return result, requests

    def test_pulses_on_then_off(self):
        result, requests = self.with_server(["echo", "echo"])
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual([request[-1] for request in requests], [0xFF00, 0])
        self.assertIn("Check the simulation GUI", result.stdout)

    def test_server_exception_still_releases_reset(self):
        result, requests = self.with_server(["exception", "echo"])
        self.assertEqual(result.returncode, 1)
        self.assertIn("illegal data address", result.stderr)
        self.assertEqual([request[-1] for request in requests], [0xFF00, 0])

    def test_wrong_transaction_is_rejected_and_reset_released(self):
        result, requests = self.with_server(["wrong-transaction", "echo"])
        self.assertEqual(result.returncode, 1)
        self.assertIn("response header", result.stderr)
        self.assertEqual(requests[-1][-1], 0)

    def test_wrong_echo_is_rejected_and_reset_released(self):
        result, requests = self.with_server(["wrong-echo", "echo"])
        self.assertEqual(result.returncode, 1)
        self.assertIn("did not echo", result.stderr)
        self.assertEqual(requests[-1][-1], 0)

    def test_lost_on_reply_still_attempts_off(self):
        result, requests = self.with_server(["drop", "echo"])
        self.assertEqual(result.returncode, 1)
        self.assertEqual([request[-1] for request in requests], [0xFF00, 0])

    def test_failed_off_reports_unknown_state(self):
        result, _ = self.with_server(["echo", "exception"])
        self.assertEqual(result.returncode, 1)
        self.assertIn("state is UNKNOWN", result.stderr)

    def test_off_only_does_not_assert_reset(self):
        result, requests = self.with_server(["echo"], "--off-only")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual([request[-1] for request in requests], [0])

    def test_invalid_options_fail_before_connecting(self):
        result = self.invoke("--coil", "-1")
        self.assertEqual(result.returncode, 2)
        self.assertIn("0..65535", result.stderr)

    def test_help_does_not_connect(self):
        result = self.invoke("--help")
        self.assertEqual(result.returncode, 0)
        self.assertIn("Usage:", result.stdout)


if __name__ == "__main__":
    unittest.main()
