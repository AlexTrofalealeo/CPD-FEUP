package Week7;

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
        
        try (DatagramSocket socket = new DatagramSocket(port)) {
            System.out.println("Server is listening on port " + port);
            byte[] buffer = new byte[1024];
            
            while (true) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                String received = new String(packet.getData(), 0, packet.getLength()).trim();
                String[] parts = received.split(" "); // <op> <id> [<value>]
                
                if (parts.length < 2) continue; // Ignora mensagens inválidas
                
                String op = parts[0];
                int id;
                try {
                    id = Integer.parseInt(parts[1]);
                } catch (NumberFormatException e) {
                    continue; // Ignora mensagens com id inválido
                }
                
                if (id < 0 || id >= noSensors) continue;

                InetAddress clientAddress = packet.getAddress();
                int clientPort = packet.getPort();
                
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
                    byte[] sendData = response.getBytes();
                    DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, clientAddress, clientPort);
                    socket.send(sendPacket);
                }
            }
        } catch (IOException e) {
            System.out.println("Server exception: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
