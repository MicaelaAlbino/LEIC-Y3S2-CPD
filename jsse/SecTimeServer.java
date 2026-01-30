import java.io.*;
import java.net.*;
import java.util.Date;
import javax.net.ssl.*;

/**
 * This program demonstrates a simple TCP/IP socket server.
 *
 * @author www.codejava.net
 */
public class SecTimeServer {

    public static void main(String[] args) {
        if (args.length < 1)
            return;

        int port = Integer.parseInt(args[0]);

        // Need a factory object

        SSLServerSocketFactory ssf = (SSLServerSocketFactory) SSLServerSocketFactory.getDefault();

        try (SSLServerSocket srvrSocket = (SSLServerSocket) ssf.createServerSocket(port)) {

            // Setup channel properties
            String[] protos = { "TLSv1.3" };
            srvrSocket.setEnabledProtocols(protos);
            String[] suites = { "TLS_AES_128_GCM_SHA256" }; // This is one of the few suites specified by RFC 8446,
                                                            // and the only one that is mandatory
            srvrSocket.setEnabledCipherSuites(suites);

            // Uncomment the following line to require client to provide its certificate
            // srvSocket.setNeedClientAuth(true);

            System.out.println("Server is listening on port " + port);

            while (true) {
                SSLSocket socket = (SSLSocket) srvrSocket.accept();

                InputStream input = socket.getInputStream();
                BufferedReader reader = new BufferedReader(new InputStreamReader(input));

                String time = reader.readLine();

                System.out.println("New client connected: " + time);

                OutputStream output = socket.getOutputStream();
                PrintWriter writer = new PrintWriter(output, true);

                writer.println(new Date().toString());
            }

        } catch (Exception e) {
            System.out.println("Server - Exception: " + e.getMessage());
            return;
        }

    }
}