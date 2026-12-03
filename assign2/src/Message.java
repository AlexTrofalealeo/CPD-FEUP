import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Message {
    private final User user;
    private final String content;
    private final LocalDateTime timestamp;
    private final MessageType type;

    public Message(User user, String content, MessageType type) {
        this.user = user;
        this.content = content;
        this.timestamp = LocalDateTime.now();
        this.type = type;
    }

    public Message(String content, MessageType type) {
        this.user = null;
        this.content = content;
        this.timestamp = LocalDateTime.now();
        this.type = type;
    }

    public Message(User user, String content) {
        this(user, content, MessageType.USER);
    }

    public String format() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM yyyy|HH:mm");
        String formattedTime = this.timestamp.format(formatter);

        switch (this.type) {
            case USER:
                return "[" + formattedTime + "] " + this.user.getUsername() + ": " + this.content;
            case SYSTEM:
                return "[ " + this.user.getUsername() + " " + this.content + " ]";
            case BOT:
                return "[" + formattedTime + "] BOT: " + this.content;
            default:
                return null;
        }
    }

    public User getUser() { return this.user; }
    public String getContent() { return this.content; }
    public LocalDateTime getTimestamp() { return this.timestamp; }
    public MessageType getType() { return this.type; }
}
