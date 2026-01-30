import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Map;

class ClientHandler_TCP implements Runnable {
    private final Socket clientSocket;
    private final Map<Integer, Sensor> sensors;

    public ClientHandler_TCP(Socket socket, Map<Integer, Sensor> sensors) {
        this.clientSocket = socket;
        this.sensors = sensors;
    }

    @Override
    public void run() {
        System.out.println("Thread iniciada: " + Thread.currentThread().getName());

        try {
            InputStream in = clientSocket.getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(in));
            OutputStream out = clientSocket.getOutputStream();
            PrintWriter writer = new PrintWriter(out, true);

            String msg = reader.readLine();
            if (msg == null) {
                clientSocket.close();
                return;
            }

            String[] parts = msg.split(" ");
            String op = parts[0];
            int id = Integer.parseInt(parts[1]);

            if (!sensors.containsKey(id)) {
                clientSocket.close();
                return;
            }

            Sensor sensor = sensors.get(id);

            if (op.equals("put")) {
                float value = Float.parseFloat(parts[2]);
                sensor.addReading(value);
                System.out.println("Received put from sensor " + id + ": " + value);
                writer.println("Sensor " + id + " updated with value " + value);
            } else if (op.equals("get")) {
                float avg = sensor.getAverage();
                String data = "avg " + id + " " + avg;
                writer.println(data);
                System.out.println("Sent avg to client: " + data);
            }

            clientSocket.close();
        } catch (Exception e) {
            System.out.println("Erro na thread: " + e.getMessage());
        }
    }
}
