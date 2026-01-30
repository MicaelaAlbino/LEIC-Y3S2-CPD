import java.net.*;
import java.io.*;
import javax.net.ssl.*;

/**
 * This program demonstrates a simple TCP/IP socket client.
 *
 * @author www.codejava.net
 */
public class SecTimeClient {

    public static void main(String[] args) {
        if (args.length < 2)
            return;

        String hostname = args[0];
        int port = Integer.parseInt(args[1]);

        // Need a factory object

        SSLSocketFactory ssf = (SSLSocketFactory) SSLSocketFactory.getDefault();

        try (SSLSocket socket = (SSLSocket) ssf.createSocket()) {

            // Setup channel properties before connecting
            String[] protos = { "TLSv1.3" };
            socket.setEnabledProtocols(protos);
            String[] suites = { "TLS_AES_128_GCM_SHA256" }; // This is one of the few suites specified by RFC 8446,
                                                            // and the only one that is mandatory
            socket.setEnabledCipherSuites(suites);

            SocketAddress srvrAddr = new InetSocketAddress(hostname, port);

            socket.connect(srvrAddr);

            OutputStream output = socket.getOutputStream();
            PrintWriter writer = new PrintWriter(output, true);
            writer.println("new Date()?".toString());

            InputStream input = socket.getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(input));

            String time = reader.readLine();

            System.out.println(time);

        } catch (UnknownHostException ex) {

            System.out.println("Server not found: " + ex.getMessage());

        } catch (IOException ex) {

            System.out.println("I/O error: " + ex.getMessage());
        }
    }
}