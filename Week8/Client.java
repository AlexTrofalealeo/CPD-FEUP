package Week8;

import java.net.*;
import java.io.*;

public class Client {
    public static void main(String[] args) {
        if (args.length < 4 || args.length > 5) {
            System.out.println("Usage: java Client <addr> <port> <op> <id> [<val>]");
            return;
        }

        String serverAddress = args[0];
        int port = Integer.parseInt(args[1]);
        String op = args[2];
        int id = Integer.parseInt(args[3]);

        Socket socket = null;
        int maxAttempts = 5;
        int attempt = 0;
        int delay = 1000; // 1s

        while (socket == null && attempt < maxAttempts) {
            try {
                socket = new Socket(serverAddress, port);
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

        try (
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
        ) {
            if (op.equals("put") && args.length == 5) {
                if (args[4].startsWith("[") && args[4].endsWith("]")) {
                    String[] values = args[4].substring(1, args[4].length() - 1).split(",");
                    for (String v : values) {
                        float value = Float.parseFloat(v.trim());
                        String message = "put " + id + " " + value;
                        out.println(message);
                        out.flush();
                        System.out.println("Sent: " + message);
                        try {
                            Thread.sleep(1000); // Espera 1 segundo
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            System.out.println("Thread was interrupted, stopping...");
                            break;
                        }
                    }
                } else {
                    float value = Float.parseFloat(args[4]);
                    String message = "put " + id + " " + value;
                    out.println(message);
                    System.out.println("Sent: " + message);
                }
            } else if (op.equals("get") && args.length == 4) {
                String message = "get " + id;
                out.println(message);
                System.out.println("Sent: " + message);
                
                socket.setSoTimeout(5000); // Evita que o cliente fique preso indefinidamente
                
                try {
                    String response = in.readLine();
                    if (response != null) {
                        System.out.println("Received: " + response);
                    } else {
                        System.out.println("Server closed connection or sent empty response.");
                    }
                } catch (SocketTimeoutException e) {
                    System.out.println("No response from server");
                }
            } else {
                System.out.println("Invalid operation");
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            try {
                socket.close();
            } catch (IOException e) { }
        }
    }
}

