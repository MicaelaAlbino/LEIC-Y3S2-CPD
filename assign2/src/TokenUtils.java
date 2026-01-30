import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.BufferedReader;

public class TokenUtils {
    public static File getTokenFile(String uuid) {
        return new File("data/tokens/client_" + uuid + ".token");
    }

    // Delete token from file
    public static void clearToken(String uuid) {
        File f = getTokenFile(uuid);
        if (f.exists())
            f.delete();
    }

    // Saves token in file
    public static void saveToken(String uuid, String token) {
        File f = getTokenFile(uuid);
        try (PrintWriter writer = new PrintWriter(new FileWriter(f))) {
            writer.println(uuid + ":" + token);
        } catch (IOException e) {
            System.out.println("[ERROR] Failed to write token file: " + e.getMessage());
        }
    }

    // Reads token from file
    public static String loadToken(String uuid) {
        File f = getTokenFile(uuid);
        if (!f.exists())
            return null;

        try (BufferedReader reader = new BufferedReader(new FileReader(f))) {
            String line = reader.readLine();
            if (line == null)
                return null;
            if (!line.startsWith(uuid + ":")) {
                System.out.println("[WARNING] Token file does not match UUID.");
                return null;
            }
            return line.substring(uuid.length() + 1); // after "uuid:"
        } catch (IOException e) {
            System.out.println("[ERROR] Failed to read token file: " + e.getMessage());
        }
        return null;
    }
}
