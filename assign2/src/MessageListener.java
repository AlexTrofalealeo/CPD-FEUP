import java.io.*;
import java.net.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.*;
import javax.net.ssl.SSLSocket;

class MessageListener extends Thread {
    private final BufferedReader in;
    private final SSLSocket socket;
    private final Lock lock = new ReentrantLock();
    private final Condition pauseCondition = lock.newCondition();
    private volatile String statusResponse = null;
    private boolean awaitingClient = false;

    private volatile boolean running = true;
    private volatile boolean paused = false;

    public MessageListener(BufferedReader in, SSLSocket socket) {
        this.in = in;
        this.socket = socket;
    }

    @Override
    public void run() {
        try {
            String response;
            while (running) {
                if (paused) {
                    lock.lock();
                    try {
                        pauseCondition.await();
                    } finally {
                        lock.unlock();
                    }
                }
                try {
                    socket.setSoTimeout(1000);
                    if ((response = in.readLine()) == null) break;
                } catch (IOException e) {
                    continue;
                }
                if (response.contains("\"status\":")) {
                    // Pause handling
                    lock.lock();
                    try {
                        awaitingClient = true;
                        statusResponse = response;
                        while (awaitingClient) {
                            if (!pauseCondition.await(5, TimeUnit.SECONDS)) awaitingClient = false;
                        }
                        statusResponse = null;
                    } finally {
                        lock.unlock();
                    }
                }
                else {
                    // Handle message
                    if (response.startsWith("{") && response.endsWith("}")) {
                        if (response.contains("\"message\":\"")) {
                            String message = response.split("\"message\":\"")[1].split("\"}")[0];
                            if (message != null) {
                                message = message
                                    .replace("\\n", "\n")
                                    .replace("\\\"", "\"")
                                    .replace("\\\\", "\\");
                                System.out.println(message);
                                continue;
                            }
                        }
                    }
                    System.out.print("(!) Failed to receive a message.");
                }
            }
        } catch (InterruptedException e) {
            // Thread interrupted while waiting or reading
            Thread.currentThread().interrupt(); // Restore interruption status
        }
    }

    // Call this to stop the thread entirely
    public void shutdown() {
        running = false;
        this.interrupt(); // In case it's blocked
    }

    // Pause message reading (while writing)
    public void pause() {
        lock.lock();
        try {
            paused = true;
        } finally {
            lock.unlock();
        }
    }

    // Resume message reading
    public void unpause() {
        lock.lock();
        try {
            try {
                socket.setSoTimeout(1000);
            } catch (SocketException e) {
                e.printStackTrace();
            }
            paused = false;
            pauseCondition.signalAll(); // Wake the thread
        } finally {
            lock.unlock();
        }
    }

    public String loadResponse() {
        long start = System.currentTimeMillis();
        while(System.currentTimeMillis() - start < 5000) {
            lock.lock();
            try {
                if (statusResponse != null) {
                    String response = statusResponse;
                    statusResponse = null;
                    awaitingClient = false;
                    pauseCondition.signalAll();
                    return response;
                }
            } finally {
                lock.unlock();
            }
        }
        return null;
    }
}
