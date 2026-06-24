package de.example.player.socket;

import de.example.player.core.Player;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Entry point for socket-based communication - Server side (Modus 7).
 * 
 * Responsibility: Run PlayerB as a server process that listens on port 9999,
 * accepts a connection from PlayerA (the client), establishes a SocketChannel,
 * and runs PlayerB as a responder. This process blocks until a client connects,
 * then proceeds with the communication protocol.
 */
public class SocketMainServer {
    private static final int PORT = 9999;

    public static void main(String[] args) {
        System.out.println("=== Socket Communication Demo - Server (Modus 7, PlayerB) ===");
        System.out.println("Listening on port " + PORT + " for client connection...");
        System.out.println();

        ServerSocket serverSocket = null;
        try {
            // Create server socket and listen for incoming connection
            serverSocket = new ServerSocket(PORT);
            System.out.println("[PlayerB] Server socket created on port " + PORT);

            // Block until client connects
            Socket clientSocket = serverSocket.accept();
            System.out.println("[PlayerB] Client connected: " + clientSocket.getInetAddress().getHostAddress());

            // Wrap the socket in a SocketChannel
            SocketChannel channel = new SocketChannel(clientSocket);

            // Create PlayerB as responder (isInitiator=false)
            Player playerB = new Player("PlayerB", "PlayerA", channel, false);

            // Run PlayerB in this thread (blocking)
            playerB.run();

        } catch (Exception e) {
            System.err.println("[PlayerB] ERROR: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // Clean up server socket
            try {
                if (serverSocket != null && !serverSocket.isClosed()) {
                    serverSocket.close();
                    System.out.println("[PlayerB] Server socket closed");
                }
            } catch (Exception e) {
                System.err.println("[PlayerB] Error closing server socket: " + e.getMessage());
            }
            System.out.println("[PlayerB] Server process terminating");
        }
    }
}
