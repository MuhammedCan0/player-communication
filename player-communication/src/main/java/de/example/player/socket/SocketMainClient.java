package de.example.player.socket;

import de.example.player.core.Player;
import java.net.Socket;

/**
 * Entry point for socket-based communication - Client side (Modus 7).
 * 
 * Responsibility: Run PlayerA as a client process that connects to the server
 * on localhost:9999, establishes a SocketChannel, and runs PlayerA as an initiator.
 * This process attempts connection with retry logic to allow server to start first.
 */
public class SocketMainClient {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 9999;
    private static final int MAX_RETRIES = 10;
    private static final long RETRY_DELAY_MS = 500;

    public static void main(String[] args) {
        System.out.println("=== Socket Communication Demo - Client (Modus 7, PlayerA) ===");
        System.out.println("Attempting to connect to " + SERVER_HOST + ":" + SERVER_PORT);
        System.out.println();

        Socket socket = null;
        try {
            // Connect to server with retry logic
            socket = connectToServer();
            System.out.println("[PlayerA] Connected to server: " + socket.getInetAddress().getHostAddress());

            // Wrap the socket in a SocketChannel
            SocketChannel channel = new SocketChannel(socket);

            // Create PlayerA as initiator (isInitiator=true)
            Player playerA = new Player("PlayerA", "PlayerB", channel, true);

            // Run PlayerA in this thread (blocking)
            playerA.run();

        } catch (Exception e) {
            System.err.println("[PlayerA] ERROR: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // Clean up socket
            try {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                    System.out.println("[PlayerA] Socket closed");
                }
            } catch (Exception e) {
                System.err.println("[PlayerA] Error closing socket: " + e.getMessage());
            }
            System.out.println("[PlayerA] Client process terminating");
        }
    }

    /**
     * Connect to server with retry logic (server might not be ready immediately).
     */
    private static Socket connectToServer() throws Exception {
        Exception lastException = null;

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                System.out.println("[PlayerA] Connection attempt " + attempt + "/" + MAX_RETRIES + "...");
                Socket sock = new Socket(SERVER_HOST, SERVER_PORT);
                System.out.println("[PlayerA] Connection successful");
                return sock;
            } catch (Exception e) {
                lastException = e;
                if (attempt < MAX_RETRIES) {
                    System.out.println("[PlayerA] Connection failed, retrying in " + RETRY_DELAY_MS + "ms...");
                    Thread.sleep(RETRY_DELAY_MS);
                }
            }
        }

        throw new Exception("Failed to connect to server after " + MAX_RETRIES + " attempts", lastException);
    }
}
