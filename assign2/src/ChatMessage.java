public class ChatMessage {
    private final String username;  // The username who sent the message
    private final String message;   // The message content

    public ChatMessage(String username, String message) {
        this.username = username;
        this.message = message;
    }

    public String getUser() {
        return username;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {
        return username + ": " + message;
    }
}
