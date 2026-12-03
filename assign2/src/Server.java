import java.net.*;
import java.io.*;
import javax.net.ssl.*;

public class Server {
    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Usage: java Server <port>");
            return;
        }
        
        int port = Integer.parseInt(args[0]);
        int maxRetries = 3;
        int retryCount = 0;
        int retryDelay = 2000; // 2 seconds

        while (retryCount < maxRetries) {
            SSLServerSocketFactory sslSrvFact = (SSLServerSocketFactory)SSLServerSocketFactory.getDefault();
            try (
                SSLServerSocket serverSocket = (SSLServerSocket)sslSrvFact.createServerSocket(port);
            ) {
                System.out.println("Server is listening on port " + port);
                
                // Create UserManager and RoomManager instances
                UserManager userManager = new UserManager();
                RoomManager roomManager = new RoomManager();
                
                while (true) {
                    // Accept a client connection
                    SSLSocket clientSocket = (SSLSocket) serverSocket.accept();
                    // Start a new thread to handle the client
                    Thread.startVirtualThread(new ClientHandler(clientSocket, userManager, roomManager));
                }
            } catch (BindException e) {
                retryCount++;
                if (retryCount < maxRetries) {
                    System.out.println("Port " + port + " is in use. Retrying in " + (retryDelay/1000) + " seconds... (Attempt " + retryCount + " of " + maxRetries + ")");
                    try {
                        Thread.sleep(retryDelay);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        System.out.println("Server interrupted while waiting to retry.");
                        return;
                    }
                } else {
                    System.out.println("Could not bind to port " + port + " after " + maxRetries + " attempts.");
                    System.out.println("Please make sure no other server is running on this port.");
                    return;
                }
            } catch (IOException e) {
                System.out.println("Server exception: " + e.getMessage());
                e.printStackTrace();
                return;
            }
        }
    }
}
