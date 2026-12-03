package Week9;

import java.io.*;
import java.net.*;

public class ClientHandler implements Runnable {

    private final Socket clientSocket;
    private final Sensor[] sensors;

    public ClientHandler(Socket clientSocket, Sensor[] sensors) {
        this.clientSocket = clientSocket;
        this.sensors = sensors;
    }

    @Override
    public void run() {
        try (
            BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)
        ) {
            String received;
            while ((received = in.readLine()) != null) {
                System.out.println("Received: " + received);
                String[] parts = received.trim().split(" ");

                if (parts.length < 2) continue; // Ignora mensagens inválidas

                String op = parts[0];
                int id;
                try {
                    id = Integer.parseInt(parts[1]);
                } catch (NumberFormatException e) {
                    continue; // Ignora mensagens com id inválido
                }

                if (id < 0 || id >= sensors.length) continue;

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

                Thread.sleep(100); // Simulate I/O time (to see concurrency benefit)
            }
        } catch (IOException | InterruptedException e) {
            System.out.println("Client error: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (IOException ignored) {}
        }
    }
    
}
