package de.example.player.socket;

import de.example.player.common.Message;
import de.example.player.common.MessageChannel;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/**
 * Socket-based message channel for inter-process communication.
 * 
 * Responsibility: Implement MessageChannel using TCP sockets for communication
 * between players running in separate JVM processes. Wraps a pre-established
 * java.net.Socket and provides send/receive via ObjectStreams for serialized
 * Message objects. The channel itself is transport-agnostic; connection setup
 * (ServerSocket.accept(), Socket construction) is delegated to Main classes.
 */
public class SocketChannel implements MessageChannel {
    private final Socket socket;
    private final ObjectOutputStream out;
    private final ObjectInputStream in;
    private volatile boolean isOpen;

    /**
     * Creates a SocketChannel wrapping an already-connected socket.
     * 
     * Note: ObjectOutputStream must be created/flushed BEFORE ObjectInputStream
     * to avoid deadlock on both ends writing headers simultaneously.
     * 
     * @param socket the connected socket (must be already established)
     * @throws IOException if streams cannot be created
     */
    public SocketChannel(Socket socket) throws IOException {
        this.socket = socket;
        // Create output stream first and flush to send header
        this.out = new ObjectOutputStream(socket.getOutputStream());
        this.out.flush();
        // Then create input stream to read the remote header
        this.in = new ObjectInputStream(socket.getInputStream());
        this.isOpen = true;
    }

    /**
     * Send a message by serializing it to the output stream.
     */
    @Override
    public void send(Message message) throws Exception {
        if (!isOpen) {
            throw new IllegalStateException("Channel is closed");
        }
        synchronized (out) {
            out.writeObject(message);
            out.flush();
        }
    }

    /**
     * Receive a message by deserializing from the input stream.
     * Blocks until a message is available.
     */
    @Override
    public Message receive() throws Exception {
        if (!isOpen) {
            throw new IllegalStateException("Channel is closed");
        }
        return (Message) in.readObject();
    }

    /**
     * Close the channel and underlying socket.
     */
    @Override
    public void close() {
        if (!isOpen) {
            return;
        }
        isOpen = false;
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("Error closing socket channel: " + e.getMessage());
        }
    }

    /**
     * Check if the channel is still operational.
     */
    @Override
    public boolean isOpen() {
        return isOpen && !socket.isClosed();
    }
}
