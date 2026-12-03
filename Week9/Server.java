package Week9;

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
                Socket clientSocket = serverSocket.accept();
                Thread.startVirtualThread(new ClientHandler(clientSocket, sensors));
            }
        } catch (IOException e) {
            System.out.println("Server exception: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
