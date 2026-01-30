import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.BufferedReader;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class UserDatabase {
    private static final String FILE_PATH = "data/users.txt";
    private static final Map<String, UserRecord> users = new HashMap<>();
    private static final ReentrantReadWriteLock userLock = new ReentrantReadWriteLock();

    public enum AuthResult {
        OK,
        INVALID_CREDENTIALS,
        CERTIFICATE_MISMATCH
    }

    private static class UserRecord {
        final String hashedPassword;
        final String uuid;

        UserRecord(String hashedPassword, String uuid) {
            this.hashedPassword = hashedPassword;
            this.uuid = uuid;
        }
    }

    static {
        // Makes sure data folder exists
        new File("data").mkdirs();

        File file = new File(FILE_PATH);
        if (!file.exists()) {
            try {
                file.createNewFile();
                System.out.println("[UserDatabase] Created new users.txt");
            } catch (IOException e) {
                System.out.println("[UserDatabase] Failed to create users.txt: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        loadUsers();
    }    

    private static void loadUsers() {
        try (BufferedReader reader = new BufferedReader(new FileReader(FILE_PATH))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(":");
                if (parts.length == 3) {
                    String username = parts[0];
                    String hashed = parts[1];
                    String uuid = parts[2];
                    users.put(username, new UserRecord(hashed, uuid));
                }
            }
        } catch (IOException e) {
            System.out.println("[UserDatabase] Failed to load users.txt: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static boolean registerUser(String username, String password, String uuid) {
        userLock.writeLock().lock();
        System.out.println("[UserDatabase] Attempting to register user: " + username);
        try {
            if (users.containsKey(username)) return false; // Username given already exists
            String hashed = HashUtil.hash(password);
            users.put(username, new UserRecord(hashed, uuid));

            // Write user credentials to users.txt
            try (PrintWriter writer = new PrintWriter(new FileWriter(FILE_PATH, true))) {
                writer.println(username + ":" + hashed + ":" + uuid);
                writer.flush();
                System.out.println("[UserDatabase] Registered user: " + username);
            } catch (IOException e) {
                System.out.println("[UserDatabase] Failed to write user " + username + ": " + e.getMessage());
                e.printStackTrace();
            }

            return true;
        } finally {
            userLock.writeLock().unlock();
        }
    }

    public static AuthResult validate(String username, String password, String uuid) {
        userLock.readLock().lock();
        try {
            UserRecord record = users.get(username);
            if (record == null) {
                return AuthResult.INVALID_CREDENTIALS;
            }
            if (!record.hashedPassword.equals(HashUtil.hash(password))) {
                return AuthResult.INVALID_CREDENTIALS;
            }
            if (!record.uuid.equals(uuid)) {
                return AuthResult.CERTIFICATE_MISMATCH;
            }
            return AuthResult.OK;
        } finally {
            userLock.readLock().unlock();
        }
        
    }

    public static boolean isUUIDRegistered(String uuid) {
        if (uuid == null) return false;

        userLock.readLock().lock();
        try {
            for (Map.Entry<String, UserRecord> entry : users.entrySet()) {
                if (entry.getValue().uuid.equals(uuid)) {
                    return true;
                }
            }
            return false;
        } finally {
            userLock.readLock().unlock();
        }
    }
}
