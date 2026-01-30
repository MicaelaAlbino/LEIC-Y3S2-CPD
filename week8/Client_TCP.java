import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;

public class Client_TCP {
    public static void main(String[] args) throws Exception {
        if (args.length < 4) {
            System.out.println("Usage: java Client <addr> <port> <op> <id> [<val>]");
            return;
        }

        String addr = args[0];
        int port = Integer.parseInt(args[1]);
        String op = args[2];
        int id = Integer.parseInt(args[3]);
        InetAddress serverAddr = InetAddress.getByName(addr);

        if (op.equals("put")) {
            if (args.length < 5) {
                System.out.println("Missing value for put");
                return;
            }

            for (int i = 4; i < args.length; i++) {
                Socket socket = tryConnect(serverAddr, port, 5, 1000);
                if (socket == null) {
                    System.out.println("Could not connect to server after multiple attempts.");
                    break;
                }

                try {
                    socket.setSoTimeout(2000); // Avoids getting stuck waiting for a response

                    OutputStream output = socket.getOutputStream();
                    PrintWriter writer = new PrintWriter(output, true);

                    float value = Float.parseFloat(args[i]);
                    String msg = "put " + id + " " + value;
                    writer.println(msg);
                    System.out.println("Sent put: " + value);

                    // Waits for server response
                    try {
                        InputStream input = socket.getInputStream();
                        BufferedReader reader = new BufferedReader(new InputStreamReader(input));
                        String response = reader.readLine();
                        if (response != null) {
                            System.out.println("Server response: " + response);
                        }
                    } catch (SocketTimeoutException e) {
                        System.out.println("No response from server (timeout).");
                    }

                    socket.close();
                    Thread.sleep(1000); // Waits 1 second before sending the next value
                } catch (IOException e) {
                    System.out.println("Connection error: " + e.getMessage());
                    break;
                }
            }

        } else if (op.equals("get")) {
            Socket socket = tryConnect(serverAddr, port, 5, 1000);
            if (socket == null) {
                System.out.println("Could not connect to server after multiple attempts.");
                return;
            }

            try {
                socket.setSoTimeout(2000);

                OutputStream output = socket.getOutputStream();
                PrintWriter writer = new PrintWriter(output, true);

                String msg = "get " + id;
                writer.println(msg);

                try {
                    InputStream input = socket.getInputStream();
                    BufferedReader reader = new BufferedReader(new InputStreamReader(input));
                    String response = reader.readLine();
                    if (response != null) {
                        System.out.println("Received: " + response);
                    } else {
                        System.out.println("No response from server.");
                    }
                } catch (SocketTimeoutException e) {
                    System.out.println("No response from server (timeout).");
                }

                socket.close();
            } catch (IOException e) {
                System.out.println("Connection error: " + e.getMessage());
            }
        }
    }

    // Tries to connect to server multiple times with delay between attempts
    private static Socket tryConnect(InetAddress serverAddr, int port, int attempts, int delayMillis) {
        for (int i = 1; i <= attempts; i++) {
            try {
                return new Socket(serverAddr, port);
            } catch (IOException e) {
                System.out.println("Attempt " + i + ": Failed to connect. Retrying...");
                try {
                    Thread.sleep(delayMillis);
                } catch (InterruptedException ignored) {}
            }
        }
        return null;
    }
}
