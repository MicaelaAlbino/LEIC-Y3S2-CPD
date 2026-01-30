import java.io.File;
import java.io.PrintWriter;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.security.cert.X509Certificate;

import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

public class Client {
    private static volatile boolean isBotTyping = false;

    public static void main(String[] args) {
        // Makes sure data folder exists
        new File("data").mkdirs();
        new File("data/tokens").mkdirs();

        if (args.length != 2) {
            System.out.println("Usage: java Client <host> <port>");
            return;
        }

        String host = args[0];
        int port = Integer.parseInt(args[1]);
        SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
        boolean EXIT = false;

        try (SSLSocket socket = (SSLSocket) factory.createSocket()) {
            socket.setEnabledProtocols(new String[] { "TLSv1.3" });
            socket.setEnabledCipherSuites(new String[] { "TLS_AES_128_GCM_SHA256" });

            System.out.println("Connecting to server...");
            socket.connect(new InetSocketAddress(host, port), 5000);
            socket.startHandshake();

            final String[] uuidBox = new String[1];

            // Extract UUID from certificate
            try {
                SSLSession session = socket.getSession();
                java.security.cert.Certificate[] localCerts = session.getLocalCertificates();
                if (localCerts != null && localCerts.length > 0) {
                    X509Certificate clientCert = (X509Certificate) localCerts[0];
                    String dn = clientCert.getSubjectX500Principal().getName();
                    uuidBox[0] = Utils.extractCN(dn);
                }
            } catch (Exception e) {
                System.out.println("[ERROR] Could not inspect local certificate: " + e.getMessage());
            }

            System.out.println("Connected to server.");

            BufferedReader serverReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter serverWriter = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader userInput = new BufferedReader(new InputStreamReader(System.in));

            String savedToken = (uuidBox[0] != null) ? TokenUtils.loadToken(uuidBox[0]) : null;
            if (savedToken != null) {
                serverWriter.println("TOKEN:" + savedToken);
            }

            // Listen to server messages
            Thread serverListener = new Thread(() -> {
                try {
                    int ch;
                    while ((ch = serverReader.read()) != -1) {
                        char c = (char) ch;

                        // Takes care of line reset
                        if (c == '\n' || c == '\r')
                            continue;

                        if (isBotTyping) {
                            if (c == '\n' || c == '\r') continue; // ignores
                            if (c == '[') {
                                // Possible start of [INTERNAL] BOT_DONE
                                StringBuilder internal = new StringBuilder();
                                internal.append(c);
                                while ((ch = serverReader.read()) != -1) {
                                    c = (char) ch;
                                    if (c == '\n' || c == '\r') break;
                                    internal.append(c);
                                }

                                String internalLine = internal.toString();
                                if (internalLine.equals("[INTERNAL] BOT_DONE")) {
                                    System.out.println(); // Forces new line for user
                                    isBotTyping = false;
                                    continue;
                                }

                                // Otherwise print normally
                                System.out.print(internalLine);
                                System.out.flush();
                                continue;
                            }

                            System.out.print(c);
                            System.out.flush();
                            continue;
                        }

                        // Accumulates initial prefix until it finds "Bot:"
                        StringBuilder maybeLine = new StringBuilder();
                        maybeLine.append(c);
                        while ((ch = serverReader.read()) != -1) {
                            c = (char) ch;
                            if (c == '\n' || c == '\r')
                                break;
                            maybeLine.append(c);
                        }

                        String line = maybeLine.toString();

                        if (isBotTyping && line.equals("[INTERNAL] BOT_DONE")) {
                            System.out.println("\n");
                            isBotTyping = false;
                            continue;
                        }

                        // Special mode: Bot beginning
                        if (line.startsWith("Bot:")) {
                            System.out.print("\u001B[32mBot: \u001B[0m"); // Only writes prefix
                            System.out.flush();
                            isBotTyping = true;
                            continue;
                        }

                        // Normal line - ends typing mode
                        isBotTyping = false;

                        if (!line.startsWith("[INTERNAL]")) {
                            if (line.startsWith("Bot:")) {
                                // Separates "Bot:" from the rest
                                int sepIndex = line.indexOf(":");
                                String prefix = line.substring(0, sepIndex + 1); // "Bot:"
                                String rest = line.substring(sepIndex + 1); // Message

                                // Prints "Bot:" in green
                                System.out.print("\u001B[32m" + prefix + "\u001B[0m");
                                System.out.println(rest);
                            } else if (line.startsWith("[System]")) {
                                // Separates "[System]" from the rest
                                int sepIndex = line.indexOf("]");
                                String prefix = line.substring(0, sepIndex + 1); // "[System]"
                                String rest = line.substring(sepIndex + 1); // Message

                                // Prints "[System]" in gray
                                System.out.print("\u001B[90m" + prefix + "\u001B[0m");
                                System.out.println(rest);
                            } else if (line.startsWith("[WARNING]")) {
                                // Prints "[WARNING]" in yellow
                                System.out.println("\u001B[33m" + line + "\u001B[0m");
                            } else if (line.startsWith("[ERROR]")) {
                                // Prints "[ERROR]" messages in red
                                System.out.println("\u001B[31m" + line + "\u001B[0m");
                            } else {
                                // Otherwise normal color
                                System.out.println(line);
                            }
                        }

                        if (line.startsWith("[INTERNAL] UUID:")) {
                            uuidBox[0] = line.substring("[INTERNAL] UUID:".length()).trim();
                            // continue;
                        }
                        if (uuidBox[0] != null && line.startsWith("[INTERNAL] TOKEN:")) {
                            String token = line.substring("[INTERNAL] TOKEN:".length()).trim();
                            TokenUtils.saveToken(uuidBox[0], token);
                        }
                    }
                } catch (IOException e) {
                    System.out.println("Server disconnected.");
                }
            });
            serverListener.start();

            // Handle user input
            String input;
            while (true) {
                while (isBotTyping) {
                    System.out.print("\r\u001B[90m[INFO]\u001B[0m Bot is typing... please wait.");
                    System.out.flush();
                    Thread.sleep(100); // Waits till bot finishes writing
                }

                // Clears "[INFO]" line
                System.out.print("\r\u001B[2K");
                System.out.flush();

                input = userInput.readLine();
                if (input == null) break;

                if (input.equalsIgnoreCase("/exit")) {
                    EXIT = true;
                    break;
                }
                if (input.equalsIgnoreCase("/logout")) {
                    TokenUtils.clearToken(uuidBox[0]);
                    System.out.println("Logged out.");
                    EXIT = true;
                    break;
                }

                serverWriter.println(input);
            }
        } catch (Exception e) {
            System.out.println("[ERROR] " + e.getMessage());
            e.printStackTrace();
        }

        if (EXIT)
            System.out.println("Goodbye!");
    }
}
