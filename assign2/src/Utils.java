import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.BufferedReader;
import java.util.Map;

public class Utils {
    public static void logServer(String msg) {
        System.out.println("\u001B[34m[Server]\u001B[0m " + msg);
    }

    public static String extractCN(String dn) {
        for (String part : dn.split(",")) {
            part = part.trim();
            if (part.startsWith("CN=")) return part.substring(3);
        }
        return null;
    }

    public static void saveUuidMapping(Map<String, String> uuidToName, Map<String, String> nameToUUID, String username, String uuid) {
        if (!uuid.equals(nameToUUID.get(username))) {
            nameToUUID.put(username, uuid);
            uuidToName.put(uuid, username); // Garanties consistency in both maps

            try (PrintWriter writer = new PrintWriter(new FileWriter(Server.UUID_MAP_FILE, true))) {
                writer.println(username + ":" + uuid);
            } catch (IOException e) {
                Utils.logServer("Failed to write UUID mapping: " + e.getMessage());
            }
        }
    }

    public static void loadUuidMappings(String UUID_MAP_FILE, Map<String, String> uuidToName, Map<String, String> nameToUUID) {
        File file = new File(UUID_MAP_FILE);
        if (!file.exists()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.contains(":")) continue;
                String[] parts = line.trim().split(":", 2);
                String username = parts[0];
                String uuid = parts[1];
                nameToUUID.put(username, uuid);
                uuidToName.put(uuid, username);
            }
            Utils.logServer("Loaded " + nameToUUID.size() + " UUID mappings.");
        } catch (IOException e) {
            Utils.logServer("Failed to load UUID mappings: " + e.getMessage());
        }
    }
}
