import java.net.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.util.Scanner;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import javax.net.ssl.*;

public class Client {
    public enum State {
        AUTH, CHOOSE_ROOM, ROOM;
    }
    public enum Command {
        BACK,
        EXIT,
        LOGOUT,
        HELP
    }
    public static class CommandException extends RuntimeException {
        private final Command command;

        public CommandException(Command command) {
            this.command = command;
        }

        public Command getCommand() {
            return command;
        }
    }

    private static final Scanner scanner = new Scanner(System.in, "UTF-8");
    private static State state = State.AUTH;
    private static String client_token;
    private static String client_room;
    private static SSLSocket socket = null;
    private static boolean isBack = false;

    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Usage: java Client <port>");
            return;
        }

        System.out.println("Welcome to the Chat System");

        // Server details
        String serverAddress = "localhost";
        int port = Integer.parseInt(args[0]);
        int maxAttempts = 5;
        int attempt = 0;
        int delay = 1000; // 1s

        // Initialize socket
        while (socket == null && attempt < maxAttempts) {
            try {
                SSLSocketFactory sslFact = (SSLSocketFactory)SSLSocketFactory.getDefault();
                socket = (SSLSocket)sslFact.createSocket(serverAddress, port);
            } catch (IOException e) {
                attempt++;
                System.out.println("Connection failed. Retrying in " + delay / 1000 + " seconds...");
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    System.out.println("Interrupted. Exiting...");
                    return;
                }
                delay *= 2; // Exponential backoff
            }
        }

        if (socket == null) {
            System.out.println("Could not connect to server. Exiting.");
            return;
        }
        else {
            System.out.println("Connected to server at " + serverAddress + ":" + port);
        }

        
        try (
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        ) {
            socket.setSoTimeout(5000); // Evita que o cliente fique preso indefinidamente
            
            while (state != null) {
                switch (state) {
                    case State.AUTH -> {
                        authentication(in, out);
                    }
                    case State.CHOOSE_ROOM -> {
                        handleRoomSelection(in, out);
                    }
                    case State.ROOM -> {
                        handleChatSession(in, out);
                    }
                    default -> {
                    }
                }
            }
            handleLogout(in, out);
        } catch (IOException e) {
            e.printStackTrace();
            System.out.println("Could not connect to the server. Exiting...");
        } finally {
            try {
                if (socket != null) socket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }   

    private static String readResponse(BufferedReader in) {                
        try {
            socket.setSoTimeout(5000);
            String response = in.readLine();
            if (response != null) {
                if (response.startsWith("{") && response.endsWith("}")) {
                    // crude JSON-like parsing
                    if (!response.contains("\"status\":") || !response.contains("\"description\":\"")) {
                        System.out.println("Missing status or description fields in the response: " + response);
                        return null;
                    }
                    String status = response.split("\"status\":")[1].split(",")[0].trim();
                    String description = response.split("\"description\":\"")[1].split("\"")[0];

                    if (status.equals("200")) {
                        if (response.contains("\"token\":\"")) {
                            String token = response.split("\"token\":\"")[1].split("\"")[0];
                            if (token != null) {
                                client_token = token;

                                if (response.contains("\"room\":\"")) {
                                    String room = response.split("\"room\":\"")[1].split("\"")[0];
                                    if (room != null) {
                                        client_room = room;
                                    }
                                }
                                return token;
                            }
                        }

                        if (response.contains("\"rooms\":")) {
                            String rooms = response.split("\"rooms\":\"\\[")[1].split("]\"")[0];
                            if (rooms != null) {
                                return rooms;
                            }
                        }

                        if (response.contains("\"room\":\"")) {
                            String room = response.split("\"room\":\"")[1].split("\"")[0];
                            if (room != null) {
                                return room;
                            }
                        }

                        if (response.contains("\"messages\":")) {
                            String messages = response.split("\"messages\":\"\\[")[1].split("]\"")[0];
                            if (messages != null) {
                                return messages;
                            }
                        }
                        
                        return null;
                    }
                    else if (status.equals("201")) {
                        return "";
                    }
                    else {
                        /* System.out.println("Status: " + status);
                        System.out.println("Description: " + description); */
                        return null;
                    }
                } else {
                    System.out.println("Unexpected response format: " + response);
                    return null;
                }
            } else {
                System.out.println("Server closed connection or sent empty response.");
                return null;
            }
        } catch (SocketTimeoutException e) {
            System.out.println("No response from server (timeout)");
            return null;
        } catch (IOException e) {
            System.out.println("Error reading server response: " + e.getMessage());
            return null;
        }
    }

    private static String readResponse(String response) {                
        if (response != null) {
            if (response.startsWith("{") && response.endsWith("}")) {
                // crude JSON-like parsing
                if (!response.contains("\"status\":") || !response.contains("\"description\":\"")) {
                    System.out.println("Missing status or description fields in the response: " + response);
                    return null;
                }
                String status = response.split("\"status\":")[1].split(",")[0].trim();
                String description = response.split("\"description\":\"")[1].split("\"")[0];

                if (status.equals("200")) {
                    if (response.contains("\"token\":\"")) {
                        String token = response.split("\"token\":\"")[1].split("\"")[0];
                        if (token != null) {
                            client_token = token;
             
                            if (response.contains("\"room\":\"")) {
                                String room = response.split("\"room\":\"")[1].split("\"")[0];
                                if (room != null) {
                                    client_room = room;
                                }
                            }
                            return token;
                        }
                    }

                    if (response.contains("\"rooms\":")) {
                        String rooms = response.split("\"rooms\":\"\\[")[1].split("]\"")[0];
                        System.out.println("ROOMS: " + rooms);
                        if (rooms != null) {
                            return rooms;
                        }
                    }

                    if (response.contains("\"room\":\"")) {
                        String room = response.split("\"room\":\"")[1].split("\"")[0];
                        if (room != null) {
                            return room;
                        }
                    }

                    if (response.contains("\"messages\":")) {
                        String messages = response.split("\"messages\":\"\\[")[1].split("]\"")[0];
                        if (messages != null) {
                            return messages;
                        }
                    }
                    
                    return null;
                }
                else if (status.equals("201")) {
                    return "";
                }
                else {
                    /* System.out.println("Status: " + status);
                    System.out.println("Description: " + description); */
                    return null;
                }
            } else {
                System.out.println("Unexpected response format: " + response);
                return null;
            }
        } else {
            System.out.println("Server closed connection or sent empty response.");
            return null;
        }
    }

    public static void sendRequest(PrintWriter out, Map<String, String> json) {
        StringBuilder request = new StringBuilder("{");

        for (Map.Entry<String, String> entry : json.entrySet()) {
            request.append("\"").append(entry.getKey()).append("\":");
            request.append("\"").append(entry.getValue().replace("\"", "\\\"")).append("\"");
            request.append(", ");
        }

        request.append("}");
        out.println(request);
    }

    private static boolean verifyInput(String input, int lowerLimit, int upperLimit) {     
        if (!handleCommand(input)) {
            try {
                int inputInt = Integer.parseInt(input);
                if (inputInt >= lowerLimit && inputInt <= upperLimit) return true;
                else {
                    System.out.println("Invalid input: enter an option between " + lowerLimit + " and " + upperLimit + " or a command.\nUse the /help command to see the command options.");
                    return false;
                }
            } catch (NumberFormatException e) {
                return false;
            }
        }
        
        return false;
    }

    private static boolean verifyInput(String input) {     
        if (!handleCommand(input) && !input.isBlank()) {
            return true;
        }
        
        return false;
    }

    private static boolean handleCommand(String input) {
        switch (input.trim()) {
            case "/back" -> throw new CommandException(Command.BACK);
            case "/exit" -> throw new CommandException(Command.EXIT);
            case "/help" -> throw new CommandException(Command.HELP);
            case "/logout" -> throw new CommandException(Command.LOGOUT);
            default -> { return false; }
        }
    }

    private static void authentication(BufferedReader in, PrintWriter out) {
        String savedToken = TokenStorage.loadToken();

        if (savedToken != null) {
            System.out.println("Attempting auto-authentication...");
            try {
                sendRequest(out, Map.of(
                    "command", "auto_login",
                    "token", savedToken
                ));

                // readResponse now handles status codes and returns null for non-200
                String responseToken = readResponse(in);

                if (responseToken != null) {
                    // If readResponse returned a token, auto-auth was successful
                    // client_token is already set in readResponse
                    System.out.println("Auto-authentication successful.");
                    if (client_room != null) {
                        isBack = true;
                        state = State.ROOM;
                    }
                    else {
                        state = State.CHOOSE_ROOM;
                    }
                    return;
                } else {
                     // If readResponse returned null, auto-auth failed (non-200 status)
                    System.out.println("Session expired. Please login again.");
                    TokenStorage.clearToken();
                }
            } catch (Exception e) {
                TokenStorage.clearToken();
            }
        }

        // Fallback to manual login if no token saved or auto-auth failed
        while(state==State.AUTH) {
            try {
                // Prompt for action (login or register)
                System.out.println("Choose an option:");
                System.out.println("1. Register");
                System.out.println("2. Login");
                System.out.print("Enter choice: ");
                String input = scanner.nextLine();

                if (!verifyInput(input, 1, 2)) continue;

                // Get username and password
                System.out.print("Enter username: ");
                String username = scanner.nextLine();
                System.out.print("Enter password: ");
                String password = scanner.nextLine();

                // Handle authentication
                int choice = Integer.parseInt(input);
                switch (choice) {
                    case 1 -> {
                        sendRequest(out, Map.of(
                            "command", "register",
                            "username", username,
                            "password", password
                        ));
                        System.out.println("Sending registration request...");

                        String token = readResponse(in);
                        if (token != null) {
                            System.out.println("Registration successful, saving token...");
                            TokenStorage.saveToken(token);
                            client_token = token;
                            state = State.CHOOSE_ROOM;
                        } else {
                            System.out.println("Registration failed. Please try again.");
                            continue;
                        }
                    }
                    case 2 -> {
                        sendRequest(out, Map.of(
                            "command", "login",
                            "username", username,
                            "password", password
                        ));
                        System.out.println("Sending login request...");

                        String token = readResponse(in);
                        if (token != null) {
                            System.out.println("Login successful.");
                            TokenStorage.saveToken(token);
                            state = State.CHOOSE_ROOM;
                        } else {
                            System.out.println("Login failed. Please try again.");
                            continue;
                        }
                    }
                    default -> {
                        System.out.println("Invalid input: enter an option between 1 and 2 or a command.\nUse the /help command to see the command options.");
                        continue;
                    }
                }

                state = State.CHOOSE_ROOM;

            } catch (CommandException e) {
                switch (e.getCommand()) {
                    case Command.BACK -> {
                        return;
                    }
                    case Command.EXIT -> {
                        state = null;
                        return;
                    }
                    case Command.LOGOUT -> {
                        return;
                    }
                    case Command.HELP -> {
                        help();
                        continue;
                    }
                    default -> {}
                }
                return;
            } catch (Exception e) {
                System.out.println("Invalid input. Please try again.");
            }
        }
    }

    private static void handleRoomSelection(BufferedReader in, PrintWriter out) {
        while (state==State.CHOOSE_ROOM) {
            try {
                System.out.println("\nSelect room type:");
                System.out.println("1. Chat Rooms");
                System.out.println("2. AI Rooms");
                System.out.print("Enter choice: ");
                String input = scanner.nextLine();
    
                if (!verifyInput(input, 1, 2)) continue;

                int choice = Integer.parseInt(input);
                switch (choice) {
                    case 1 -> {
                        if (!handleChatRooms(in, out, "chat")) continue;
                    }
                    case 2 -> {
                        if (!handleChatRooms(in, out, "ai")) continue;
                    }
                    default -> {
                        System.out.println("Invalid input: enter an option between 1 and 2 or a command.\nUse the /help command to see the command options.");
                        continue;
                    }
                }

                state=State.ROOM;
            } catch (CommandException e) {
                switch (e.getCommand()) {
                    case Command.BACK -> {
                        handleLogout(in, out);
                        state=State.AUTH;
                        return;
                    }
                    case Command.EXIT -> {
                        state = null;
                        return;
                    }
                    case Command.LOGOUT -> {
                        handleLogout(in, out);
                        return;
                    }
                    case Command.HELP -> {
                        help();
                        continue;
                    }
                    default -> {}
                }
                return;
            } catch (Exception e) {
                System.out.println("Invalid input. Please try again.");
            }
        }
    }

    private static boolean handleChatRooms(BufferedReader in, PrintWriter out, String type) {
        while (true) {
            try {
                System.out.println("\nAvailable Rooms:");
                sendRequest(out, Map.of(
                    "command", "list_rooms",
                    "type", type,
                    "token", client_token
                ));
    
                String rooms_string = readResponse(in);
                List<String> rooms = new ArrayList<String>();
                if (rooms_string == null) {
                    state = State.AUTH;
                    return false;
                }
                if (rooms_string.isBlank()) {
                    System.out.println("No rooms available. You must create a new one.");
                }
                else {
                    String[] parts = rooms_string.split(",");
                    rooms = Arrays.asList(parts);
                    for (String room : rooms) {
                        if (!room.isBlank()) {
                            System.out.println("-> " + room.trim());
                        }
                    }
                }
    
                System.out.println("\nInput a room name or a command.\nUse the /help command to see the command options.");
                System.out.println("To create a new room, input a non-existent room name.");
                System.out.print("Room name: ");
                String input = scanner.nextLine().trim();
    
                if (input.isBlank()) {
                    System.out.println("Invalid room name.");
                    continue;
                }

                if (!verifyInput(input)) continue;
                else {
                    boolean advance = true;
                    String prompt = null;
                    if (!rooms.contains(input.trim())) {
                        System.out.println("The " + input.trim() + " room doesn't exist. Do you want to create a new room? (yes/no)");
                        while (true) {
                            String choice = scanner.nextLine().trim();
                            
                            if (choice.equals("yes") || choice.equals("y")) {
                                if (type.equals("ai")) {
                                    System.out.println("Write a prompt for the AI room Bot.");
                                    while(true) {
                                        prompt = scanner.nextLine().trim();
                                        if (prompt==null || prompt.isBlank()) {
                                            System.out.println("Invalid prompt. Please try again.");
                                            continue;
                                        }
                                        break;
                                    }
                                }
                                break;
                            }
                            else if (choice.equals("no") || choice.equals("n")) {
                                advance = false;
                                break;
                            }
                            else System.out.println("Invalid input. Please enter yes(y) or no(n).");
                        }
                    }
                    if (advance) {
                        if (type.equals("ai") && prompt!=null) {
                            sendRequest(out, Map.of(
                                "command", "join_room",
                                "type", type,
                                "room", input.trim(),
                                "prompt", prompt,
                                "token", client_token
                            ));
                        }
                        else {
                            sendRequest(out, Map.of(
                                "command", "join_room",
                                "type", type,
                                "room", input.trim(),
                                "token", client_token
                            ));
                        }
                        
                        String room = readResponse(in);
                        if (room != null) {
                            client_room = room;
                            break;
                        }
                    }
                }
            } catch (CommandException e) {
                switch (e.getCommand()) {
                    case Command.BACK -> {
                        return false;
                    }
                    case Command.EXIT -> {
                        state = null;
                        return false;
                    }
                    case Command.LOGOUT -> {
                        handleLogout(in, out);
                        return false;
                    }
                    case Command.HELP -> {
                        help();
                        continue;
                    }
                    default -> {
                        return false;
                    }
                }
            } catch (Exception e) {
                System.out.println("Invalid input. Please try again. Error: "+ e.getMessage());
            }
        }

        return true;
    }

    private static void handleChatSession(BufferedReader in, PrintWriter out) {
        System.out.println("\nYou are now in a Chat Room. Write messages or a command.\nUse the /help command to see the command options.");
        System.out.println("To send a message, just type it and press Enter.");

        if (isBack) {
            sendRequest(out, Map.of(
                "command", "get_messages",
                "token", client_token
            ));

            String messages = readResponse(in);
            if (messages == null) return;

            for (String message : messages.split(", ")) {
                System.out.println(message);
            }

            isBack=false;
        }

        MessageListener messageListener = new MessageListener(in, socket);
        messageListener.start();
        
        while (state==State.ROOM) {
            try {
                Thread.sleep(50);
                messageListener.pause(); //stops receiving messages while writing -> avoid I/O console conflicts (not ideal)
                System.out.print("> ");
                String message = scanner.nextLine();
                messageListener.unpause();
    
                if (!verifyInput(message)) {
                    // Clean input line
                    System.out.print("\u001B[A");
                    System.out.print("\r");
                    System.out.print("\u001B[2K");
                    System.out.flush();
                    continue;
                }
                
                // Clean input line
                System.out.print("\u001B[A");
                System.out.print("\r");
                System.out.print("\u001B[2K");
                System.out.flush();

                sendRequest(out, Map.of(
                    "command", "send_message",
                    "message", message,
                    "token", client_token
                ));

                if (readResponse(messageListener.loadResponse()) == null) {
                    System.out.println("(!) Failed to send message.");
                    continue;
                }

            } catch (CommandException e) {
                switch (e.getCommand()) {
                    case Command.BACK -> {
                        
                        sendRequest(out, Map.of(
                            "command", "leave_room",
                            "token", client_token
                        ));
    
                        if (readResponse(messageListener.loadResponse()) == null) continue;

                        messageListener.shutdown();

                        client_room = null;
                        state = State.CHOOSE_ROOM;
                        return;
                    }
                    case Command.EXIT -> {
                        state = null;
                        messageListener.shutdown();
                        try {
                            Thread.sleep(1500);
                        } catch (InterruptedException e1) {
                            e1.printStackTrace();
                        }
                        return;
                    }
                    case Command.LOGOUT -> {
                        handleLogout(messageListener, out);
                        messageListener.shutdown();
                        return;
                    }
                    case Command.HELP -> {
                        messageListener.pause();
                        help();
                        messageListener.unpause();
                        continue;
                    }
                    default -> {
                        messageListener.shutdown();
                        return;
                    }
                }
            } catch (Exception e) {
                System.out.println("Invalid input. Please try again. Exception: " + e.getClass().getName() + " - " + e.getMessage());
            }
        }
    }

    private static void help() {
        System.out.println("Available commands:");
        System.out.println("/back - Go back to previous menu");
        System.out.println("/exit - Exit the application");
        System.out.println("/logout - Log out of your account");
        System.out.println("/help - Show this help message");
        System.out.println("\nPress Enter to leave.");

        scanner.nextLine();
    }

    private static void handleLogout(BufferedReader in, PrintWriter out) {
        try {
            if (client_token != null) {
                sendRequest(out, Map.of(
                    "command", "logout",
                    "token", client_token
                ));

                String response = readResponse(in);
                if (response != null) {
                    System.out.println("Successfully logged out.");
                }
            }
        } catch (Exception e) {
            System.out.println("Error during logout: " + e.getMessage());
        } finally {
            // Clean up client state
            TokenStorage.clearToken();
            client_token = null;
            client_room = null;
            state = State.AUTH;
        }
    }

    private static void handleLogout(MessageListener messageListener, PrintWriter out) {
        try {
            if (client_token != null) {
                sendRequest(out, Map.of(
                    "command", "logout",
                    "token", client_token
                ));

                String response = readResponse(messageListener.loadResponse());
                if (response != null) {
                    System.out.println("Successfully logged out.");
                }
            }
        } catch (Exception e) {
            System.out.println("Error during logout: " + e.getMessage());
        } finally {
            // Clean up client state
            TokenStorage.clearToken();
            client_token = null;
            client_room = null;
            state = State.AUTH;
        }
    }
}
