import java.io.PrintWriter;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.locks.ReentrantLock;
import java.net.URL;
import java.net.HttpURLConnection;

public class AIChatRoom extends ChatRoom {
    private String roomPrompt;                                                  // The prompt for this AI room
    private List<ChatMessage> chatHistory;                                      // List to store [username, message] as ChatMessage objects
    private volatile boolean isBotProcessing = false;                           // Flag to know if bot is still answering/processing previous input
    private static final int MAX_HISTORY = 100;                                 // Limit for chat history
    private static final ReentrantLock newMessageLock = new ReentrantLock();
    private static final ReentrantLock handlePromptLock = new ReentrantLock();

    // Constructor to initialize the AI room with a prompt and call the parent constructor
    public AIChatRoom(String name, String roomPrompt) {
        super(name);  // Calls the constructor of the parent class ChatRoom
        this.roomPrompt = roomPrompt;
        this.chatHistory = new ArrayList<>();
    }

    // Add a new message to the chat history with the username
    public void addMessage(String username, String message) {
        newMessageLock.lock();
        // Call the parent class's broadcast method to notify all clients
        //super.broadcast(username + ": " + message);
        try{        
            // Add to chat history
            if (chatHistory.size() >= MAX_HISTORY) {
                chatHistory.remove(0);  // Remove the oldest message if history exceeds max size
            }
            chatHistory.add(new ChatMessage(username, message));  // Store the message along with the username}
        } finally {newMessageLock.unlock();}
    }

    public void handlePrompt(String prompt, String requester, PrintWriter out) {
        handlePromptLock.lock();
        try {
            if (isBotProcessing) {
                broadcast("Bot: [ERROR] Still processing previous prompt. Please wait...");
                return;
            }

            isBotProcessing = true;
            String context = getContextForAI();
            streamAIResponse(context, requester, out);
        } finally {
            isBotProcessing = false;
            handlePromptLock.unlock();
        }
    }

    // Get the full context (prompt + chat history)
    public String getContextForAI() {
        StringBuilder context = new StringBuilder();
        context.append("Initial prompt: ").append(roomPrompt).append("\n");

        // General model introduction
        context.append("This is a chatroom. You are the AI assistant.\n");
        context.append("You are required to remember all the context of the conversaton.\n");
        context.append("Do NOT mention that you read the conversation.\n");
        context.append("Do NOT repeat your prompts multiple times.\n");
        context.append("Do NOT answer the same prompts multiple times.\n");
        context.append("Only greet the user once.\n");
        context.append("Do NOT repeat or rephrase the user's question, only if you deem necessary for the answer.\n");
        context.append("Respond to all prompts that start with '?' even if they are not questions.\n");
        context.append("If different users message at the same time, respond to both prompts the best way you can.\n");

        // Add each message from the history
        for (ChatMessage entry : chatHistory) {
            context.append(entry.toString()).append("\n");
        }

        return context.toString();
    }

    private void streamAIResponse(String context, String requester, PrintWriter outToUser) {
        try {
            URL url = new URL("http://localhost:11434/api/generate");
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");

            StringBuilder sb = new StringBuilder();
            for (char c : context.toCharArray()) {
                switch (c) {
                    case '"': sb.append("\\\""); break;
                    case '\\': sb.append("\\\\"); break; // necessário para manter barras simples no JSON
                    case '\b': sb.append("\\b"); break;
                    case '\f': sb.append("\\f"); break;
                    case '\n': sb.append("\\n"); break;
                    case '\r': sb.append("\\r"); break;
                    case '\t': sb.append("\\t"); break;
                    default:
                        if (c < 0x20 || c > 0x7E) {
                            sb.append(String.format("\\u%04x", (int) c));
                        } else {
                            sb.append(c);
                        }
                }
            }
            String escapedPrompt = sb.toString();

            String json = String.format(
                "{\"model\": \"llama3\", \"prompt\": \"%s\", \"stream\": true}",
                escapedPrompt
            );

            try (OutputStream os = connection.getOutputStream()) {
                os.write(json.getBytes("utf-8"));
            }

            StringBuilder fullResponse = new StringBuilder();

            try (BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                String inputLine;
                outToUser.println("Bot:");
                outToUser.flush();

                while ((inputLine = in.readLine()) != null) {
                    int i = inputLine.indexOf("\"response\":");
                    if (i != -1) {
                        int start = inputLine.indexOf("\"", i + 11) + 1;
                        int end = inputLine.indexOf("\"", start);
                        if (start != -1 && end != -1) {
                            String partial = inputLine.substring(start, end)
                                                    .replace("\\n", "\n")
                                                    .replace("\\\"", "\"");

                            for (char c : partial.toCharArray()) {
                                fullResponse.append(c);
                                broadcastPartial(Character.toString(c), outToUser);
                                Thread.sleep(35); // Adjusts typing speed
                            }
                        }
                    }
                    if (inputLine.contains("\"done\":true")) {
                        break;
                    }
                }
            }

            for (PrintWriter client : getClients()) {
                if (client != outToUser) {
                    client.println("Bot:"); // só uma vez
                    client.println(fullResponse.toString());
                }
            }

            System.out.println("[ChatRoom " + getName() + "] \u001B[32mBot:\u001B[0m " + fullResponse.toString());
            super.broadcast("[INTERNAL] BOT_DONE");
        } catch (Exception e) {
            broadcast("Bot: [ERROR] " + e.getMessage());
            e.printStackTrace();
        }
    }
}
