import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.locks.ReentrantLock;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;

public class Server {
    public static final Map<String, ChatRoom> rooms = new HashMap<>();
    public static final Map<String, UserSession> tokenSessions = new HashMap<>();   // token -> session
    public static final Map<String, String> uuidToName = new HashMap<>();           // uuid -> username   
    public static final Map<String, String> nameToUUID = new HashMap<>();           // username -> uuid
    static final ReentrantLock roomLock = new ReentrantLock();
    static final ReentrantLock tokenLock = new ReentrantLock();
    static final ReentrantLock reloadLock = new ReentrantLock();

    public static final String UUID_MAP_FILE = "data/uuid_map.txt";
    public static volatile SSLContext sslContext;
    public static volatile boolean running = false;
    public static volatile SSLServerSocket serverSocket;
    public static int serverPort;

    public static class UserSession {
        public String room;             // Current room
        public final String uuid;
        public final long expiryTime;   // Expiration timestamp
    
        public UserSession(String uuid, String room, long expiryTime) {
            this.uuid = uuid;
            this.room = room;
            this.expiryTime = expiryTime;
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.out.println("Usage: java Server <port>");
            return;
        }

        new File("data").mkdirs();
        Utils.loadUuidMappings(UUID_MAP_FILE, uuidToName, nameToUUID);

        serverPort = Integer.parseInt(args[0]);

        // Initialize SSL context
        sslContext = SSLUtils.createSSLContext();
        serverSocket = SSLUtils.createSecureSocket(serverPort);
        running = true;

        System.out.println("Secure chat server running on port " + serverPort);

        // Initialize chat rooms
        rooms.put("Library", new ChatRoom("Library"));
        rooms.put("Kitchen", new ChatRoom("Kitchen"));
        rooms.put("Gaming", new ChatRoom("Gaming"));

        // Automatic cleanup of expired tokens (every 5 minutes)
        Thread.startVirtualThread(() -> {
            while (true) {
                long now = System.currentTimeMillis();
                tokenLock.lock();
                try {
                    tokenSessions.entrySet().removeIf(entry -> now > entry.getValue().expiryTime);
                } finally {
                    tokenLock.unlock();
                }
                try { Thread.sleep(5 * 60 * 1000); } catch (InterruptedException ignored) {}
            }
        });

        while (true) {
            try {
                SSLSocket clientSocket = (SSLSocket) serverSocket.accept();
                System.out.println("New client connected from " + clientSocket.getInetAddress());
                Thread.startVirtualThread(() -> {
                    try {
                        new ClientHandler(clientSocket).run();
                    } catch (Exception e) {
                        System.out.println("Error in ClientHandler: " + e.getMessage());
                        e.printStackTrace();
                    }
                });
            } catch (IOException e) {
                if (!running) {
                    Utils.logServer("Socket closed intentionally for SSLContext reload.");
                    // Waits reconnection
                    Thread.sleep(50);
                    continue;
                } else {
                    Utils.logServer("Error accepting connection: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }
    }
}
