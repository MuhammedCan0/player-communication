package de.example.player.common;

/**
 * Abstract interface for player-to-player communication.
 * 
 * Responsibility: Define the contract for sending and receiving messages,
 * allowing different transport implementations (in-process, sockets, etc.)
 * without affecting the Player logic. This is the Strategy pattern applied
 * to communication transport. The Player class depends only on this interface,
 * not on specific implementations.
 */
public interface MessageChannel {
    
    /**
     * Send a message through this channel.
     * 
     * @param message the message to send
     * @throws Exception if the message cannot be sent
     */
    void send(Message message) throws Exception;
    
    /**
     * Receive a message from this channel.
     * This method blocks until a message is available.
     * 
     * @return the received message
     * @throws Exception if the message cannot be received or channel is closed
     */
    Message receive() throws Exception;
    
    /**
     * Gracefully close the channel and release all resources.
     */
    void close();
    
    /**
     * Check if the channel is still operational.
     * 
     * @return true if the channel is ready to send/receive messages
     */
    boolean isOpen();
}
