package Week7;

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

        try (DatagramSocket socket = new DatagramSocket()) {
            InetAddress serverInetAddress = InetAddress.getByName(serverAddress);

            if (op.equals("put") && args.length == 5) {
                if (args[4].startsWith("[") && args[4].endsWith("]")) {
                    String[] values = args[4].substring(1, args[4].length() - 1).split(",");
                    for (String v : values) {
                        float value = Float.parseFloat(v.trim());
                        String message = "put " + id + " " + value;
                        byte[] sendData = message.getBytes();
                        DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, serverInetAddress, port);
                        socket.send(sendPacket);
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
                    byte[] sendData = message.getBytes();
                    DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, serverInetAddress, port);
                    socket.send(sendPacket);
                    System.out.println("Sent: " + message);
                }
            } else if (op.equals("get") && args.length == 4) {
                String message = "get " + id;
                byte[] sendData = message.getBytes();
                DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, serverInetAddress, port);
                socket.send(sendPacket);
                
                byte[] receiveBuffer = new byte[1024];
                DatagramPacket receivePacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                socket.setSoTimeout(5000); // Evita que o cliente fique preso indefinidamente
                
                try {
                    socket.receive(receivePacket);
                    String received = new String(receivePacket.getData(), 0, receivePacket.getLength()).trim();
                    System.out.println("Received: " + received);
                } catch (SocketTimeoutException e) {
                    System.out.println("No response from server");
                }
            } else {
                System.out.println("Invalid operation");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}

