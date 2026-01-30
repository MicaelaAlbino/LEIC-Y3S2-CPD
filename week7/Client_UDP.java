import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

public class Client_UDP {
    public static void main(String[] args) throws Exception {
        if (args.length < 4) {
            System.out.println("Usage: java Client <addr> <port> <op> <id> [<val>]");
            return;
        }

        String addr = args[0];
        int port = Integer.parseInt(args[1]);
        String op = args[2];
        int id = Integer.parseInt(args[3]);

        DatagramSocket socket = new DatagramSocket();
        InetAddress serverAddr = InetAddress.getByName(addr);

        if (op.equals("put")) {
            if (args.length < 5) {
                System.out.println("Missing value for put");
                socket.close();
                return;
            }

            for(int i = 4; i < args.length; i++) {
                float value = Float.parseFloat(args[i]);
                String msg = "put " + id + " " + value;
                byte[] data = msg.getBytes();
                DatagramPacket packet = new DatagramPacket(data, data.length, serverAddr, port);
                socket.send(packet);
                System.out.println("Sent put: " + value);

                // Waits for server response
                socket.setSoTimeout(1000);
                byte[] buffer = new byte[1024];
                DatagramPacket reply = new DatagramPacket(buffer, buffer.length);
                try {
                    socket.receive(reply);
                    String response = new String(reply.getData(), 0, reply.getLength());
                    System.out.println("Server response: " + response);
                } catch (Exception e) {
                    System.out.println("No response from server. It might be offline.");
                }
                Thread.sleep(1000); // Waits 1 second before sending the next value
            }

            socket.close();

        } else if (op.equals("get")) {
            String msg = "get " + id;
            byte[] data = msg.getBytes();
            DatagramPacket packet = new DatagramPacket(data, data.length, serverAddr, port);
            socket.send(packet);

            socket.setSoTimeout(2000); // Avoids getting stuck waiting for a response
            byte[] buffer = new byte[1024];
            DatagramPacket reply = new DatagramPacket(buffer, buffer.length);
            try {
                socket.receive(reply);
                String response = new String(reply.getData(), 0, reply.getLength());
                System.out.println("Received: " + response);
            } catch (Exception e) {
                System.out.println("No response from server.");
            }
        }

        socket.close();
    }
}
