import java.net.Socket;
import java.io.PrintWriter;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.security.cert.X509Certificate;

import javax.net.ssl.SSLPeerUnverifiedException;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocket;

public class ClientHandler implements Runnable {
    private String promptAI = "";
    final Socket socket;

    AIChatRoom currentAIRoom;
    ChatRoom currentRoom;
    BufferedReader in;
    PrintWriter out;
    String username;
    String token;
    String uuid;

    public ClientHandler(SSLSocket socket) {
        this.socket = socket;
    }

    private void printRoomList() {
        out.println("Available rooms:");
        for (String room : Server.rooms.keySet()) {
            out.println(" - " + room);
        }
        out.println("Enter room name:");
    }

    private boolean hasPrompt(String input){
        int index = input.indexOf("|");

        // Check if "|" exists in the string
        if (index != -1) {
            // Get everything after the "|" character
            String rightOfPipe = input.substring(index + 1).trim(); // trim() to remove any leading spaces
            promptAI = rightOfPipe;
            System.out.println("Prompt '|': " + rightOfPipe);
            return true;
        } else {
            System.out.println("No '|' character was not found, please introduce a prompt for a valid AI ChatRoom to be created.");
            return false;
        }
    }

    private boolean handleMessageLoop(boolean isAI) throws IOException {
        out.println("Type /leave to exit the room, /logout to log out, or /exit to quit.");

        String message;
        while ((message = in.readLine()) != null) {
            switch (message.toLowerCase()) {
                case "/leave":
                    if (isAI) {
                        currentAIRoom.leave(out, username);
                        currentAIRoom = null;
                    } else {
                        currentRoom.leave(out, username);
                        currentRoom = null;
                        out.println("You have left the room.");
                    }
                    return true;

                case "/logout":
                    if (isAI && currentAIRoom != null) {
                        currentAIRoom.leave(out, username);
                        currentAIRoom = null;
                    } else if (!isAI && currentRoom != null) {
                        currentRoom.leave(out, username);
                        currentRoom = null;
                    }
                    AuthHandler.handleLogout(this);
                    return false;

                case "/exit":
                    if (isAI && currentAIRoom != null) {
                        currentAIRoom.leave(out, username);
                        currentAIRoom = null;
                    } else if (!isAI && currentRoom != null) {
                        currentRoom.leave(out, username);
                        currentRoom = null;
                    }
                    out.println("Exiting session.");
                    return false;

                default:
                    if (isAI) {
                        currentAIRoom.broadcast(username + ": " + message);
                        currentAIRoom.addMessage(username, message);
                        if (message.startsWith("?")) {
                            String prompt = message.substring(1).trim();
                            System.out.println("Prompt: " + prompt);
                            currentAIRoom.handlePrompt(prompt, username, out);
                        }
                    } else {
                        currentRoom.broadcast(username + ": " + message);
                    }
            }

            if ((!isAI && currentRoom == null) || (isAI && currentAIRoom == null)) break;
        }
        return message != null;
    }

    @Override
    public void run() {
        try {
            try {
                SSLSession session = ((SSLSocket) socket).getSession();
                X509Certificate cert = (X509Certificate) session.getPeerCertificates()[0];
                String dn = cert.getSubjectX500Principal().getName();
                uuid = Utils.extractCN(dn); // CN=<uuid>
                Utils.logServer("Client connected with UUID: " + uuid);
            } catch (SSLPeerUnverifiedException e) {
                Utils.logServer("Client connected WITHOUT certificate. Will allow registration only.");
            }

            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            out.println("Welcome to the Chat Server!");

            if (!AuthHandler.authenticate(this)) {
                socket.close();
                return;
            }

            while (true) {
                if (currentRoom != null) {
                    out.println("You were reconnected to your previous room.");
                    if (!handleMessageLoop(false)) return;
                    continue;
                }
                if (currentAIRoom != null) {
                    out.println("You were reconnected to your previous AI room.");
                    if (!handleMessageLoop(true)) return;
                    continue;
                }

                printRoomList();

                String roomName = in.readLine();

                if (roomName == null) {
                    out.println("No room selected. Please enter a room name.");
                    break;
                }
                if (roomName.trim().isEmpty()) {
                    out.println("Invalid room name. Please enter a valid room name.");
                    continue;
                }

                // Check AI Room
                boolean isAI = roomName.startsWith("AI");

                if (isAI) {
                    if (!hasPrompt(roomName)) continue;

                    Server.roomLock.lock();
                    try {
                        if (!Server.rooms.containsKey(roomName)) {
                            out.println("Creating new AI room...");
                            Server.rooms.put(roomName, new AIChatRoom(roomName, promptAI));
                        }
                        currentAIRoom = (AIChatRoom) Server.rooms.get(roomName);
                    } finally {
                        Server.roomLock.unlock();
                    }

                    if (currentAIRoom == null) {
                        out.println("Failed to join AI room.");
                        continue;
                    }

                    currentAIRoom.join(out, username);
                    SessionUtils.updateUserSessionRoom(this, roomName);

                    out.println("Joined AI room '" + roomName + "'. To talk to the bot, start your message with '?'");
                    if (!handleMessageLoop(true)) return;

                } else {
                    Server.roomLock.lock();
                    try {
                        if (!Server.rooms.containsKey(roomName)) {
                            out.println("Creating new room...");
                            Server.rooms.put(roomName, new ChatRoom(roomName));
                        }
                        currentRoom = Server.rooms.get(roomName);
                    } finally {
                        Server.roomLock.unlock();
                    }

                    if (currentRoom == null) {
                        out.println("Failed to join room. Try again.");
                        continue;
                    }

                    currentRoom.join(out, username);
                    SessionUtils.updateUserSessionRoom(this, roomName);

                    out.println("Joined room '" + roomName + "'.");
                    if (!handleMessageLoop(false)) return;
                }
            }
        } catch (IOException e) {
            System.out.println("Client disconnected: " + e.getMessage());
        } finally {
            if (username != null) {
                if (currentRoom != null) currentRoom.leave(out, username);
                if (currentAIRoom != null) currentAIRoom.leave(out, username);
            }
        }
    }
}
