import java.io.IOException;

public class AuthHandler {
    public static boolean handleLogout(ClientHandler context) throws IOException {
        if (context.token != null) {
            Server.tokenLock.lock();
            try {
                Server.tokenSessions.remove(context.token);
            } finally {
                Server.tokenLock.unlock();
            }
        }
        context.out.println("You have been logged out.");
        return false;
    }

    public static void printAuthMenu(ClientHandler context) {
        // After authentication
        if (context.token != null && context.username != null) {
            context.out.println("Please use one of the following commands: /logout or /exit.");
        // Before registering new user with no certificate
        } else if (context.uuid == null) {
            context.out.println("Please use one of the following commands: /register or /exit.");
        // Before login with valid certificate
        } else {
            context.out.println("Please use one of the following commands: /login or /exit.");
        }
    }

    public static boolean handleLogin(ClientHandler context) throws IOException {
        context.out.println(" ---- Login ---- ");
        context.out.println("Username:");
        context.username = context.in.readLine();
        context.out.println("Password:");
        String password = context.in.readLine();

        UserDatabase.AuthResult result = UserDatabase.validate(context.username, password, context.uuid);
        if (result == UserDatabase.AuthResult.CERTIFICATE_MISMATCH) {
            context.out.println("[ERROR] Certificate does not match user.");
            return false;
        } else if (result == UserDatabase.AuthResult.INVALID_CREDENTIALS) {
            context.out.println("[ERROR] Invalid credentials.");
            return false;
        }

        SessionUtils.createSession(context);
        context.out.println("Authenticated successfully!");
        context.out.println("Welcome, " + context.username + "!");
        context.out.println("[INTERNAL] UUID:" + context.uuid);
        context.out.println("[INTERNAL] TOKEN:" + context.token);
        Utils.logServer("Created session token for user '" + context.username + "' with UUID: " + context.uuid);
        return true;
    }

    public static boolean handleRegister(ClientHandler context) throws IOException {
        context.out.println("---------- Register ----------");
        while (true) {
            context.out.println("Enter new username:");
            String newUser = context.in.readLine();
            context.out.println("Enter password:");
            String newPass = context.in.readLine();

            if (context.uuid == null) {
                context.uuid = java.util.UUID.randomUUID().toString();
                Utils.logServer("Generated UUID for user '" + newUser + "': " + context.uuid);
                context.out.println("[INTERNAL] UUID:" + context.uuid);
            }

            if (UserDatabase.registerUser(newUser, newPass, context.uuid)) {
                context.username = newUser;

                if (context.uuid != null) {
                    try {
                        String scriptPath = "./scripts/genkeystore.sh";
                        ProcessBuilder pb = new ProcessBuilder(scriptPath, context.uuid, newUser);
                        pb.inheritIO();
                        Process p = pb.start();
                        int exitCode = p.waitFor();
                        if (exitCode != 0) {
                            Utils.logServer("Failed to register certificate for " + newUser + " (UUID: " + context.uuid + ")");
                        } else {
                            Utils.logServer("Certificate imported for " + newUser + " (UUID: " + context.uuid + ")");
                            SSLUtils.reloadSslContextAndSocket();
                            Utils.logServer("SSLContext reloaded to include new client certificate.");
                        }
                    } catch (Exception e) {
                        Utils.logServer("Error running genkeystore.sh: " + e.getMessage());
                        e.printStackTrace();
                    }
                }

                SessionUtils.createSession(context);
                Utils.saveUuidMapping(Server.uuidToName, Server.nameToUUID, context.username, context.uuid);
                context.out.println("Registered successfully!");
                context.out.println("Next time, use the UUID: " + context.uuid + " to launch the program.");
                context.out.println("[INTERNAL] TOKEN:" + context.token);
                Utils.logServer("Created session token for user '" + context.username + "' with UUID: " + context.uuid);
                return true;
            } else {
                context.out.println("[ERROR] Username already taken.");
            }
        }
    }

    public static boolean authenticate(ClientHandler context) throws IOException {
        String possibleToken = null;
        if (context.uuid != null) {
            // Check for automatic token
            context.socket.setSoTimeout(100); // 100ms: tries to read fast, doesnt block indefinitely
            try {
                possibleToken = context.in.readLine();
            } catch (IOException e) {
                // No token -> resume normal behaviour
            }
            context.socket.setSoTimeout(0); // Reset normal behaviour
        }

        boolean isToken = (context.uuid != null && possibleToken != null && possibleToken.startsWith("TOKEN:"));

        if (isToken) {
            String tokenCandidate = possibleToken.substring("TOKEN:".length()).trim();

            Server.UserSession userSession;
            Server.tokenLock.lock();
            try {
                userSession = Server.tokenSessions.get(tokenCandidate);
            } finally {
                Server.tokenLock.unlock();
            }

            if (userSession != null &&
                System.currentTimeMillis() <= userSession.expiryTime &&
                userSession.uuid.equals(context.uuid)) {

                context.token = tokenCandidate;
                context.username = Server.uuidToName.get(context.uuid);

                if (userSession.room != null && Server.rooms.containsKey(userSession.room)) {
                    ChatRoom room = Server.rooms.get(userSession.room);
                    if (room instanceof AIChatRoom) {
                        context.currentAIRoom = (AIChatRoom) room;
                        context.currentAIRoom.join(context.out, context.username);
                        context.out.println("Reconnected to AI room: " + userSession.room);
                    } else {
                        context.currentRoom = room;
                        context.currentRoom.join(context.out, context.username);
                        context.out.println("Reconnected to room: " + userSession.room);
                    }
                } else {
                    context.out.println("Session valid. Please choose a room.");
                }
                return true;
            } else {
                Utils.logServer("Invalid or expired token for user " + context.uuid + "." + "Login needed.");
                printAuthMenu(context);
            }
        } else {
            printAuthMenu(context);
        }

        while (true) {
            String authChoice;

            // Use input already provided if not token
            if (possibleToken != null && !isToken) {
                authChoice = possibleToken;
                possibleToken = null;
            } else {
                authChoice = context.in.readLine();
            }

            if (authChoice == null) return false;

            switch (authChoice.toLowerCase()) {
                case "/login":
                    if (context.uuid == null) {
                        context.out.println("[ERROR] You need a certificate to login. Please /register first.");
                    } else if (handleLogin(context)) {
                        return true;
                    }
                    break;

                case "/register":
                    if (context.uuid != null) {
                        context.out.println("[ERROR] You are already registered. Please /login.");
                    } else if (handleRegister(context)) {
                        return true;
                    }
                    break;

                case "/exit":
                    context.out.println("Exiting without authentication.");
                    return false;

                default:
                    context.out.println("[ERROR] Unknown command.");
            }
            printAuthMenu(context);
        }
    }
}
