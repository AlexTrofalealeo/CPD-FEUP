package Week8;

import java.net.*;
import java.io.*;

/*
 * DATAGRAM PACKET 
 *      - InetAddress <- getByName()
 * 
 * DATAGRAM SOCKET
 *      - send()
 *      - receive() <- blocking
 *      - bind()
 * 
 * STRING -> Byte[]
 * BYTE[] -> String -> trim() -> split
 */
public class Server {
    public static void main(String[] args) {
        if (args.length != 2) {
            System.out.println("Usage: java Server <port> <no_sensors>");
            return;
        }
        
        int port = Integer.parseInt(args[0]);
        int noSensors = Integer.parseInt(args[1]);
        Sensor[] sensors = new Sensor[noSensors];
        
        for (int i = 0; i < noSensors; i++) {
            sensors[i] = new Sensor(i);
        }
        
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server is listening on port " + port);
            
            while (true) {
                try (Socket clientSocket = serverSocket.accept()) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                    PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true);
                    
                    String received;
                    while ((received = in.readLine()) != null) {
                        System.out.println("Received: " + received);
                        String[] parts = received.trim().split(" "); // <op> <id> [<value>]

                        if (parts.length < 2) continue; // Ignora mensagens inválidas

                        String op = parts[0];
                        int id;
                        try {
                            id = Integer.parseInt(parts[1]);
                        } catch (NumberFormatException e) {
                            continue; // Ignora mensagens com id inválido
                        }

                        if (id < 0 || id >= noSensors) continue;

                        if (op.equals("put") && parts.length == 3) {
                            try {
                                float value = Float.parseFloat(parts[2]);
                                sensors[id].addValue(value);
                            } catch (NumberFormatException e) {
                                continue; // Ignora mensagens com valor inválido
                            }
                        } else if (op.equals("get") && parts.length == 2) {
                            float avg = sensors[id].getAverage();
                            String response = "Sensor " + id + " Average: " + avg;
                            out.println(response);
                        }
                    }
                } catch (IOException e) {
                    System.out.println("Connection error: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.out.println("Server exception: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
