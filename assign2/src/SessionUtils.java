public class SessionUtils {
    public static void createSession(ClientHandler context) {
        context.token = java.util.UUID.randomUUID().toString();
        long expiry = System.currentTimeMillis() + (60 * 60 * 1000);

        Server.tokenLock.lock();
        try {
            Server.tokenSessions.put(context.token, new Server.UserSession(context.uuid, null, expiry));
        } finally {
            Server.tokenLock.unlock();
        }
    }

    public static void updateUserSessionRoom(ClientHandler context, String roomName) {
        if (context.token != null) {
            Server.tokenLock.lock();
            try {
                Server.UserSession session = Server.tokenSessions.get(context.token);
                if (session != null) session.room = roomName;
            } finally {
                Server.tokenLock.unlock();
            }
        }
    }
}
