import java.util.*;
import java.util.concurrent.locks.ReentrantLock;
import java.time.LocalDateTime;
import java.io.PrintWriter;

public class Room {

    public enum RoomType {
        CHAT_ROOM,
        AI_ROOM
    }

    private String name;
    private RoomType type;
    private String prompt;
    private List<Message> messages;
    private final Map<User, LocalDateTime> participants;
    private final List<String> history;
    private final ReentrantLock lock;
    
    public Room(String name) {
        this.name = name;
        this.type = RoomType.CHAT_ROOM;
        this.messages = new ArrayList<>();
        this.history = new ArrayList<>();
        this.participants = new HashMap<>();
        this.lock = new ReentrantLock();
    }

    public Room(String name, String prompt) {
        this.name = name;
        this.type = RoomType.AI_ROOM;
        this.prompt = prompt;
        this.messages = new ArrayList<>();
        this.history = new ArrayList<>();
        this.history.add(
            """
                {\"role\":\"system\", 
                \"content\":\"%s\"}
            """.formatted(this.prompt)
        );
        this.participants = new HashMap<>();
        this.lock = new ReentrantLock();
    }

    public void addParticipant(User user) {
        lock.lock();
        try {
            participants.put(user, LocalDateTime.now());
            Thread.sleep(10);
            addSystemMessage(user,"entered the room");
        } catch (InterruptedException e) {
            e.printStackTrace();
        } finally {
            lock.unlock();
        }
    }

    public void removeParticipant(User user) {
        lock.lock();
        try {
            if (participants.containsKey(user)) {
                participants.remove(user);
                addSystemMessage(user,"left the room");
            }
        } finally {
            lock.unlock();
        }
    }

    public boolean isParticipant(User user) {
        lock.lock();
        try {
            if (participants.containsKey(user)) {
                return true;
            }
            else {
                return false;
            }
        } finally {
            lock.unlock();
        }
    }

    public LocalDateTime getEntryTime(User user) {
        lock.lock();
        try {
            return participants.get(user);
        } finally {
            lock.unlock();
        }
    }

    public void addSystemMessage(User user, String content) {
        lock.lock();
        try {
            Message sysMessage = new Message(user, content, MessageType.SYSTEM);
            messages.add(sysMessage);
            broadcast(sysMessage.format());
        } finally {
            lock.unlock();
        }
    }

    public void addAIMessage(String content) {
        lock.lock();
        try {
            Message aiMessage = new Message(content, MessageType.BOT);
            messages.add(aiMessage);
            history.add(
                """
                    {\"role\":\"assistant\", 
                    \"content\":\"%s\"}
                """.formatted(aiMessage.getContent())
            );
            broadcast(aiMessage.format());
        } finally {
            lock.unlock();
        }
    }
    
    public void addMessage(Message message) {
        lock.lock();
        try {
            this.messages.add(message);
            history.add(
                """
                    {\"role\":\"user\", 
                    \"content\":\"%s\"}
                """.formatted(message.getContent())
            );
            broadcast(message.format());
        } finally {
            lock.unlock();
        }
    }

    public void broadcast(String message) {
        lock.lock();
        try {
            for (User user : participants.keySet()) {
                PrintWriter writer = ClientHandler.getWriterForUser(user);
                if (writer != null) {
                    writer.println("{\"message\":\"" + message + "\"}");
                }
            }
        } finally {
            lock.unlock();
        }
    }
    
    public List<String> getMessages(User user) {
        lock.lock();
        try {
            List<String> msgs = new ArrayList<>();
            LocalDateTime entryTime = getEntryTime(user);
            if (entryTime == null) {
                return null;
            }
            for (Message message : this.messages) {
                if (message.getTimestamp().isAfter(entryTime)) {
                    msgs.add(message.format());
                }
            }
            return msgs;
        } finally {
            lock.unlock();
        }
    }

    public List<String> getHistory() {
        lock.lock();
        try {
            return this.history;
        } finally {
            lock.unlock();
        }
    }

    public String getName() {
        return this.name;
    }

    public RoomType getType() {
        return this.type;
    }

    public String getPrompt() {
        return this.prompt;
    }
}
