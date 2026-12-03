import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;

public class UserManager {
    private final Map<String, User> users;
    private final ReentrantLock lock;

    public UserManager() {
        this.users = new HashMap<>();
        this.lock = new ReentrantLock();

        users.put("Cristiano", new User("Cristiano", "12345"));
        users.put("Zaidu", new User("Zaidu", "12345"));
        users.put("Eder", new User("Samu", "2016"));
    }

    public User register(String username, String password) {
        lock.lock();
        try {
            if (users.containsKey(username)) return null;
            User user = new User(username, password);
            users.put(username, user);
            generateToken(user);
            return user;
        } finally {
            lock.unlock();
        }
    }

    public User login(String username, String password) {
        lock.lock();
        try {
            User user = users.get(username);
            if (user == null) {
                System.out.println("User not found");
                return null;
            } else if (!user.checkPassword(password)) {
                System.out.println("Invalid password");
                return null;
            }
            if (!user.isTokenValid()) {
                generateToken(user);
            }
            return user;
        } finally {
            lock.unlock();
        }
    }

    public String generateToken(User user) {
        String token = UUID.randomUUID().toString();
        LocalDateTime expiry = LocalDateTime.now().plusHours(2); // token valid for 2 hours
        user.setToken(token);
        user.setTokenExpiry(expiry);
        return token;
    }

    public User checkToken(String token) {
        lock.lock();
        try {
            for (User user : users.values()) {
                if (token.equals(user.getToken()) && user.isTokenValid()) {
                    return user;
                }
            }
            return null;
        } finally {
            lock.unlock();
        }
    }
}
