import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.util.HashMap;
import java.util.Map;

class Sensor {
    float total = 0;
    int count = 0;

    void addReading(float val) {
        total += val;
        count++;
    }

    float getAverage() {
        return count == 0 ? 0 : total / count;
    }
}

public class Server_UDP {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.out.println("Usage: java Server <port> <no_sensors>");
            return;
        }

        int port = Integer.parseInt(args[0]);
        int noSensors = Integer.parseInt(args[1]);

        Map<Integer, Sensor> sensors = new HashMap<>();
        for (int i = 0; i < noSensors; i++) {
            sensors.put(i, new Sensor());
        }

        @SuppressWarnings("resource")
        DatagramSocket socket = new DatagramSocket(port);
        byte[] buffer = new byte[1024];

        System.out.println("Server running on port " + port);

        while (true) {
            DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
            socket.receive(packet);
            String msg = new String(packet.getData(), 0, packet.getLength());

            String[] parts = msg.split(" ");
            String op = parts[0];
            int id = Integer.parseInt(parts[1]);

            if (!sensors.containsKey(id)) continue;

            if (op.equals("put")) {
                float value = Float.parseFloat(parts[2]);
                sensors.get(id).addReading(value);
                System.out.println("Received put from sensor " + id + ": " + value);

                // Send server response
                String reply = "Sensor " + id + " updated with value " + value;
                byte[] replyData = reply.getBytes();
                DatagramPacket replyPacket = new DatagramPacket(
                    replyData, replyData.length,
                    packet.getAddress(), packet.getPort()
                );
                socket.send(replyPacket);
            } else if (op.equals("get")) {
                float avg = sensors.get(id).getAverage();
                String reply = "avg " + id + " " + avg;
                byte[] replyData = reply.getBytes();
                DatagramPacket replyPacket = new DatagramPacket(
                    replyData, replyData.length,
                    packet.getAddress(), packet.getPort()
                );
                socket.send(replyPacket);
                System.out.println("Sent avg to client: " + reply);
            }
        }
    }
}
