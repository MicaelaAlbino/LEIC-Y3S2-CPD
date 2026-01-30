import java.io.FileInputStream;
import java.security.KeyStore;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.SSLServerSocketFactory;

public class SSLUtils {
    public static SSLServerSocket createSecureSocket(int port) throws Exception {
        SSLServerSocketFactory factory = Server.sslContext.getServerSocketFactory();
        SSLServerSocket socket = (SSLServerSocket) factory.createServerSocket(port);
        socket.setEnabledProtocols(new String[]{"TLSv1.3"});
        socket.setEnabledCipherSuites(new String[]{"TLS_AES_128_GCM_SHA256"});
        socket.setWantClientAuth(true);
        return socket;
    }

    public static SSLContext createSSLContext() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        try (FileInputStream keyStoreFile = new FileInputStream("ssl/server.keys")) {
            keyStore.load(keyStoreFile, "123456".toCharArray());
        }

        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        try (FileInputStream trustStoreFile = new FileInputStream("ssl/truststore")) {
            trustStore.load(trustStoreFile, "123456".toCharArray());
        }

        KeyManagerFactory kmf = KeyManagerFactory.getInstance("SunX509");
        kmf.init(keyStore, "123456".toCharArray());

        TrustManagerFactory tmf = TrustManagerFactory.getInstance("SunX509");
        tmf.init(trustStore);

        SSLContext context = SSLContext.getInstance("TLSv1.3");
        context.init(kmf.getKeyManagers(), tmf.getTrustManagers(), null);
        return context;
    }

    public static void reloadSslContextAndSocket() {
        Server.reloadLock.lock();
        try {
            Utils.logServer("Reloading SSLContext and SSLServerSocket...");
            Server.sslContext = createSSLContext();
            Server.running = false;
            Server.serverSocket.close(); // causes IOException in .accept()
            // Briefly waits to ensure thread .accept() stops
            Thread.sleep(50);

            Server.serverSocket = createSecureSocket(Server.serverPort);
            Server.running = true;

            Utils.logServer("Reload complete.");
        } catch (Exception e) {
            Utils.logServer("Reload failed: " + e.getMessage());
            e.printStackTrace();
        } finally {
            Server.reloadLock.unlock();
        }
    }
}
