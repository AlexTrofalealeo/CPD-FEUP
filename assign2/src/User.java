import java.time.LocalDateTime;
import java.util.Objects;

public class User { 
    private final String username; 
    private final String password; 
    private String token;
    private LocalDateTime tokenExpiry;

    public User(String username, String password) { 
        this.username = username; 
        this.password = password; 
    }

    public boolean checkPassword(String password) { 
        return this.password.equals(password);
    }

    public String getUsername() { 
        return this.username;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public LocalDateTime getTokenExpiry() { return tokenExpiry; }
    public void setTokenExpiry(LocalDateTime tokenExpiry) { this.tokenExpiry = tokenExpiry; }

    public boolean isTokenValid() {
        return token != null && tokenExpiry != null && tokenExpiry.isAfter(LocalDateTime.now());
    }

    @Override
    public boolean equals(Object o) { 
        if (this == o) return true; 
        if (!(o instanceof User)) return false;
        User user = (User) o;
        return this.username.equals(user.username);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.username);
    }
}