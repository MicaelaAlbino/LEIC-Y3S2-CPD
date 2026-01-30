import java.io.PrintWriter;
import java.util.Set;
import java.util.HashSet;
import java.util.concurrent.locks.ReentrantLock;

public class ChatRoom {
    private final String name;
    private final Set<PrintWriter> clients = new HashSet<>();
    private static final ReentrantLock joinLeaveLock = new ReentrantLock();
    private static final ReentrantLock broadcastLock = new ReentrantLock();

    public ChatRoom(String name) {
        this.name = name;
    }

    protected Set<PrintWriter> getClients() {
        return clients;
    }

    public String getName() {
        return name;
    }

    public void join(PrintWriter out, String username) {
        joinLeaveLock.lock();
        try {
            broadcast("[System] >>> " + username + " joined the room '" + name + "'");  // All other clients in that room can see who entered
            clients.add(out);
        } finally{ joinLeaveLock.unlock();}
    }

    public void leave(PrintWriter out, String username) {
        joinLeaveLock.lock();
        try {
            clients.remove(out);
            broadcast("[System] <<< " + username + " left the room '" + name + "'");    // All other clients in that room can see who left
        } finally{ joinLeaveLock.unlock();}
    }

    public void broadcastPartial(String content, PrintWriter onlyTo) {
        broadcastLock.lock();
        try {
            if (onlyTo != null) {
                onlyTo.print(content); // overwrite current line
                onlyTo.flush();
            }
        } finally {
            broadcastLock.unlock();
        }
    }

    public void broadcast(String message) {
        broadcastLock.lock();
        try {
            if (!message.startsWith("[INTERNAL]")) {
                if (message.startsWith("[System]")) {
                    int sepIndex = message.indexOf("]");
                    String prefix = message.substring(0, sepIndex + 1); // [System]
                    String rest = message.substring(sepIndex + 1);
                    System.out.println("[ChatRoom " + name + "] " + "\u001B[90m" + prefix + "\u001B[0m" + rest);
                } else {
                    System.out.println("[ChatRoom " + name + "] " + message);
                }
            }

            for (PrintWriter client : clients) {
                client.println(message);
            }
        } finally{ broadcastLock.unlock();}
    }
}
