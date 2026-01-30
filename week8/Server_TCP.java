import java.net.Socket;
import java.net.ServerSocket;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

class Sensor {
    private float total = 0;
    private int count = 0;
    private final ReentrantLock lock = new ReentrantLock();

    public void addReading(float val) {
        lock.lock();
        try {
            total += val;
            count++;
        } finally {
            lock.unlock();
        }
    }

    public float getAverage() {
        lock.lock();
        try {
            return count == 0 ? 0 : total / count;
        } finally {
            lock.unlock();
        }
    }
}

public class Server_TCP {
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

        ServerSocket serverSocket = new ServerSocket(port);
        System.out.println("Server running on port " + port);

        while (true) {
            Socket clientSocket = serverSocket.accept();
            Thread t = new Thread(new ClientHandler_TCP(clientSocket, sensors), "ClientThread-" + clientSocket.getPort());
            t.start();
        }
    }
}
