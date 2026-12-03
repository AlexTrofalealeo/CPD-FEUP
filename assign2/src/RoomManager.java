import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class RoomManager {
    private final Map<String, Room> rooms;
    private final ReentrantLock lock;

    public RoomManager() {
        this.rooms = new HashMap<>();
        this.lock = new ReentrantLock();
        
        // Criar algumas salas padrão
        createChatRoom("General");
        createChatRoom("Tech");
        createChatRoom("Random");
        createAIRoom("Football", "You are an european football expert. You should answer every question mentioning some famous football figure to justify your opinion.");
    }

    public Room createChatRoom(String name) {
        lock.lock();
        try {
            if (rooms.containsKey(name)) {
                return null;
            }
            Room room = new Room(name);
            rooms.put(name, room);

            return room;
        } finally {
            lock.unlock();
        }
    }

    public Room createAIRoom(String name, String prompt) {
        lock.lock();
        try {
            if (rooms.containsKey(name)) {
                return null;
            }
            Room room = new Room(name, prompt);
            rooms.put(name, room);

            return room;
        } finally {
            lock.unlock();
        }
    }

    public Room getRoom(String name) {
        lock.lock();
        try {
            return rooms.get(name);
        } finally {
            lock.unlock();
        }
    }

    public List<String> listChatRooms() {
        lock.lock();
        try {
            List<String> chatRooms = new ArrayList<>();
            for (Room room : rooms.values()) {
                if (room.getType() == Room.RoomType.CHAT_ROOM) {
                    chatRooms.add(room.getName());
                }
            }
            return chatRooms;
        } finally {
            lock.unlock();
        }
    }

    public List<String> listAIRooms() {
        lock.lock();
        try {
            List<String> aiRooms = new ArrayList<>();
            for (Room room : rooms.values()) {
                if (room.getType() == Room.RoomType.AI_ROOM) {
                    aiRooms.add(room.getName());
                }
            }
            return aiRooms;
        } finally {
            lock.unlock();
        }
    }

    public boolean roomExists(String name) {
        lock.lock();
        try {
            return rooms.containsKey(name);
        } finally {
            lock.unlock();
        }
    }

    public Room findUserRoom(User user) {
        for (Room room : rooms.values()) {
            if (room.isParticipant(user)) {
                return room;
            }
        }
        return null;
    }
} 