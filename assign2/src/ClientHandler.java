import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.net.ssl.SSLSocket;

public class ClientHandler implements Runnable {
    private final SSLSocket clientSocket;
    private final UserManager userManager;
    private final RoomManager roomManager;
    private User currentUser;
    private Room currentRoom;
    private static final int MAX_REQUESTS_PER_MINUTE = 60;
    private Instant lastRequestTime;
    private int requestCount;
    private static final Map<User, PrintWriter> userWriters = new ConcurrentHashMap<>();

    public ClientHandler(SSLSocket clientSocket, UserManager userManager, RoomManager roomManager) {
        this.clientSocket = clientSocket;
        this.userManager = userManager;
        this.roomManager = roomManager;
        this.lastRequestTime = Instant.now();
        this.requestCount = 0;
    }

    private boolean checkRateLimit() {
        Instant now = Instant.now();
        if (Duration.between(lastRequestTime, now).toMinutes() >= 1) {
            requestCount = 0;
            lastRequestTime = now;
        }
        requestCount++;
        return requestCount <= MAX_REQUESTS_PER_MINUTE;
    }

    private static String getRequestElement(String request, String element) {
        if (request.startsWith("{") && request.endsWith("}")) {
            // crude JSON-like parsing
            return request.split("\"" + element + "\":\"")[1].split("\"")[0].trim();
        } else {
            return null;
        }
    }

    public static void sendRequest(PrintWriter out, Map<String, String> json) {
        StringBuilder request = new StringBuilder("{");

        for (Map.Entry<String, String> entry : json.entrySet()) {
            request.append("\"").append(entry.getKey()).append("\":");
            if (entry.getKey().equals("status")) {
                request.append(entry.getValue().replace("\"", "\\\""));
            }
            else {
                request.append("\"").append(entry.getValue().replace("\"", "\\\"")).append("\"");
            }
            request.append(", ");
        }

        if (json.size()==1) {
            request.setLength(request.length() - 2); // Remove last ", "
        }

        request.append("}");
        System.out.println("Sent: " + request);
        out.println(request);
    }

    @Override
    public void run() {
        try (
            BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(new OutputStreamWriter(clientSocket.getOutputStream(), StandardCharsets.UTF_8), true)
        ) {
            String received;
            while ((received = in.readLine()) != null) {
                if (!checkRateLimit()) {
                    sendRequest(out, Map.of(
                        "status", "429",
                        "description", "Rate limit exceeded. Please try again later."
                    ));
                    break;
                }

                System.out.println("Received: " + received);
                String op = getRequestElement(received, "command");
                
                if(received.isBlank() || op == null || op.isBlank()) continue;

                switch (op) {
                    case "auto_login" -> {
                        String token = getRequestElement(received, "token");
                        if (token != null && !token.isBlank()) {
                            User user = userManager.checkToken(token);
                            if (user != null) {
                                currentUser=user;
                                userWriters.put(user, out);

                                currentRoom=roomManager.findUserRoom(user);
                                if (currentRoom != null) {
                                    sendRequest(out, Map.of(
                                        "status", "200",
                                        "description", "Auto-authentication successful for User " + user.getUsername(),
                                        "token", token,
                                        "room", currentRoom.getName()
                                    ));
                                }
                                else {
                                    sendRequest(out, Map.of(
                                        "status", "200",
                                        "description", "Auto-authentication successful for User " + user.getUsername(),
                                        "token", token
                                    ));
                                }

                            } else {
                                sendRequest(out, Map.of(
                                    "status", "401",
                                    "description", "Auto-authentication failed. Invalid token"
                                ));
                            }
                        } else {
                            sendRequest(out, Map.of(
                                "status", "400",
                                "description", "Auto-authentication failed. No token provided"
                            ));
                        }
                    }
                    case "register" -> {                    
                        String username = getRequestElement(received, "username");
                        String password = getRequestElement(received, "password");
                        if (username!=null && !username.isBlank() && password!=null && !password.isBlank()) {
                            User user = userManager.register(username, password);
                            if (user != null) {
                                currentUser = user;
                                userWriters.put(user, out);
                                sendRequest(out, Map.of(
                                    "status", "200",
                                    "description", "Registration successful for User " + user.getUsername(),
                                    "token", user.getToken()
                                ));
                            } else {
                                sendRequest(out, Map.of(
                                    "status", "409",
                                    "description", "Registration failed. Username " + username + " already exists"
                                ));
                            }
                        }
                    }
                    case "login" -> {
                        String username = getRequestElement(received, "username");;
                        String password = getRequestElement(received, "password");;
                        if (username!=null && !username.isBlank() && password!=null && !password.isBlank()) {
                            User user = userManager.login(username, password);
                            if (user != null) {
                                currentUser = user;
                                userWriters.put(user, out);
                                sendRequest(out, Map.of(
                                    "status", "200",
                                    "description", "Authentication successful for User " + user.getUsername(),
                                    "token", user.getToken()
                                ));
                            } else {
                                sendRequest(out, Map.of(
                                    "status", "401",
                                    "description", "Authentication failed. Invalid username or password"
                                ));
                            }
                        }
                    }
                    case "list_rooms" -> {
                        String type = getRequestElement(received, "type");
                        String token = getRequestElement(received, "token");
                        if (type!=null && !type.isBlank() && token!=null && !token.isBlank()) {

                            if (userManager.checkToken(token) != currentUser) {
                                sendRequest(out, Map.of(
                                    "status", "401",
                                    "description", "Invalid user token"
                                ));
                                continue;
                            }

                            List<String> rooms;
                            switch (type) {
                                case "chat" -> {
                                    rooms = roomManager.listChatRooms();
                                }
                                case "ai" -> {
                                    rooms = roomManager.listAIRooms();
                                }
                                default -> {
                                    continue;
                                }
                            }
                            sendRequest(out, Map.of(
                                "status", "200",
                                "description", "Success getting " + type + " available rooms",
                                "rooms", rooms.toString()
                            ));
                        }
                    }
                    case "join_room" -> {
                        String type = getRequestElement(received, "type");
                        String roomName = getRequestElement(received, "room");
                        String token = getRequestElement(received, "token");
                        if (roomName!=null && !roomName.isBlank() && type!=null && !type.isBlank() && token!=null && !token.isBlank()) {

                            if (userManager.checkToken(token) != currentUser) {
                                sendRequest(out, Map.of(
                                    "status", "401",
                                    "description", "Invalid user token"
                                ));
                                continue;
                            }

                            switch (type) {
                                case "chat" -> {
                                    System.out.println("Getting room: " + roomName);
                                    Room room = roomManager.getRoom(roomName);
                                    if (room == null) {
                                        System.out.println("Creating room: " + roomName);
                                        room = roomManager.createChatRoom(roomName);
                                        if (room != null) {
                                            sendRequest(out, Map.of(
                                                "status", "200",
                                                "description", "Success creating new room " + room.getName(),
                                                "room", room.getName()
                                            ));
                         
                                            currentRoom=room;
                                            room.addParticipant(currentUser);
                                        } else {
                                            System.out.println("Error creating new room: " + roomName);
                                            sendRequest(out, Map.of(
                                                "status", "409",
                                                "description", "Error creating new room " + roomName
                                            ));
                                        }
                                    }
                                    else {
                                        sendRequest(out, Map.of(
                                            "status", "200",
                                            "description", "Success joining room " + room.getName(),
                                            "room", room.getName()
                                        ));
                                        currentRoom=room;
                                        room.addParticipant(currentUser);
                                    }
                                }
                                case "ai" -> {
                                    System.out.println("Getting room: " + roomName);
                                    Room room = roomManager.getRoom(roomName);
                                    if (room == null) {
                                        System.out.println("Creating room: " + roomName);
                                        String prompt = getRequestElement(received, "prompt");
                                        if (prompt!=null && !prompt.isBlank()) {
                                            room = roomManager.createAIRoom(roomName, prompt);
                                            if (room != null) {
                                                sendRequest(out, Map.of(
                                                    "status", "200",
                                                    "description", "Success creating new room " + room.getName(),
                                                    "room", room.getName()
                                                ));
            
                                                currentRoom=room;
                                                room.addParticipant(currentUser);
                                            } else {
                                                System.out.println("Error creating new room: " + roomName);
                                                sendRequest(out, Map.of(
                                                    "status", "409",
                                                    "description", "Error creating new room " + roomName
                                                ));
                                            }
                                        }
                                    }
                                    else {  
                                        sendRequest(out, Map.of(
                                            "status", "200",
                                            "description", "Success joining room " + room.getName(),
                                            "room", room.getName()
                                        ));
            
                                        currentRoom=room;
                                        room.addParticipant(currentUser);
                                    }
                                }
                                default -> {
                                    continue;
                                }
                            }
                        }
                    }
                    case "send_message" -> {
                        String message = getRequestElement(received, "message");
                        String token = getRequestElement(received, "token");
                        if (message!=null && !message.isBlank() && token!=null && !token.isBlank()) {

                            if (userManager.checkToken(token) != currentUser) {
                                sendRequest(out, Map.of(
                                    "status", "401",
                                    "description", "Invalid user token"
                                ));
                                continue;
                            }

                            if (currentRoom == null) {
                                sendRequest(out, Map.of(
                                    "status", "404",
                                    "description", "You must be in a room to send messages"
                                ));
                                continue;
                            }

                            currentRoom.addMessage(new Message(currentUser, message));

                            if (currentRoom.getType() == Room.RoomType.AI_ROOM) {

                                try {
                                    sendRequest(out, Map.of(
                                        "status", "201",
                                        "description", "Success sending message to room " + currentRoom.getName()
                                    ));
                                    
                                    sendRequest(out, Map.of(
                                        "message", "Please wait. The assistant is writing... (press Enter to refresh)"
                                    ));

                                    String aiResponse = OllamaClient.sendPrompt("llama3", currentRoom.getHistory());
                                    if (aiResponse != null) {
                                        currentRoom.addAIMessage(aiResponse);
                                    }
                                    else {
                                        currentRoom.addAIMessage("Sorry, something went wrong. Couldn't process your message, please try again");
                                    }
                                } catch (IOException e) {
                                    sendRequest(out, Map.of(
                                        "status", "500",
                                        "error", "Failed to connect to AI engine"
                                    ));
                                }
                            } 
                            else {
                                sendRequest(out, Map.of(
                                    "status", "201",
                                    "description", "Success sending message to room " + currentRoom.getName()
                                ));
                            }
                        }
                    }
                    case "get_messages" -> {
                        String token = getRequestElement(received, "token");
                        if (token!=null && !token.isBlank()) {
                            if (userManager.checkToken(token) != currentUser) {
                                sendRequest(out, Map.of(
                                    "status", "401",
                                    "description", "Invalid user token"
                                ));

                                continue;
                            }

                            if (currentRoom == null) {
                                sendRequest(out, Map.of(
                                    "status", "404",
                                    "description", "You must be in a room to send messages"
                                ));
                                continue;
                            }

                            List<String> messages = currentRoom.getMessages(currentUser);
                            sendRequest(out, Map.of(
                                "status", "200",
                                "description", "Success getting room " + currentRoom.getName() + " messages",
                                "messages", messages.toString()
                            ));
                        }
                    }
                    case "leave_room" -> {
                        String token = getRequestElement(received, "token");
                        if (token!=null && !token.isBlank()) {
                            if (userManager.checkToken(token) != currentUser) {
                                sendRequest(out, Map.of(
                                    "status", "401",
                                    "description", "Invalid user token"
                                ));

                                continue;
                            }

                            sendRequest(out, Map.of(
                                "status", "201",
                                "description", "Success leaving room " + currentRoom.getName()
                            ));

                            if (currentRoom != null) {
                                currentRoom.removeParticipant(currentUser);
                                currentRoom = null;
                                continue;
                            }
                        }
                    }
                    case "logout" -> {
                        String token = getRequestElement(received, "token");
                        if (token!=null && !token.isBlank()) {
                            if (userManager.checkToken(token) != currentUser) {
                                sendRequest(out, Map.of(
                                    "status", "401",
                                    "description", "Invalid user token"
                                ));
                                continue;
                            }

                            if (currentRoom != null) {
                                currentRoom.removeParticipant(currentUser);
                                currentRoom = null;
                            }
                            
                            userWriters.remove(currentUser);
                            currentUser = null;

                            sendRequest(out, Map.of(
                                "status", "201",
                                "description", "Successfully logged out"
                            ));
                        }
                    }
                    default -> {
                        sendRequest(out, Map.of(
                            "status", "400",
                            "description", "Invalid command or missing arguments."
                        ));
                    }
                }
            }
        } catch (SocketTimeoutException e) {
            System.out.println("Client timeout: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        } finally {
            try {
                if (currentRoom != null && currentUser != null) {
                    userWriters.remove(currentUser);
                    currentUser = null;
                    currentRoom = null;
                }
                clientSocket.close();
            } catch (IOException ignored) {}
        }
    }

    public static PrintWriter getWriterForUser(User user) {
        return userWriters.get(user);
    }
}
