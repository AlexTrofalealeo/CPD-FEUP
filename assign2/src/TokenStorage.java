import java.io.*;
import java.nio.file.*;

public class TokenStorage {
    private static final String TOKEN_FILE = "token";

    public static void saveToken(String token) {
        try {
            Files.writeString(Paths.get(TOKEN_FILE), token);
        } catch (IOException e) {
            System.out.println("Error saving token: " + e.getMessage());
        }
    }

    public static String loadToken() {
        try {
            // System.out.println("Attempting to load token from: " + TOKEN_FILE);
            if (!Files.exists(Paths.get(TOKEN_FILE))) {
                // System.out.println("Token file does not exist");
                return null;
            }
            String token = Files.readString(Paths.get(TOKEN_FILE)).trim();
            return token;
        } catch (IOException e) {
            System.out.println("Error loading token: " + e.getMessage());
            return null;
        }
    }

    public static void clearToken() {
        try {
            Files.deleteIfExists(Paths.get(TOKEN_FILE));
        } catch (IOException e) {
            System.out.println("Error clearing token: " + e.getMessage());
        }
    }
}