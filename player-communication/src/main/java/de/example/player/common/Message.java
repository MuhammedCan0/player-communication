package de.example.player.common;

import java.io.Serializable;

/**
 * Represents a message exchanged between two players.
 * 
 * Responsibility: Encapsulate message data including content, sender/recipient identification,
 * and control signals (shutdown). Must be serializable to support both in-process (thread)
 * and socket-based communication. Immutable design ensures thread-safety across different
 * communication transports.
 */
public class Message implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String content;
    private final String senderId;
    private final String recipientId;
    private final boolean isShutdownSignal;

    /**
     * Constructor for a regular message.
     *
     * @param content the message content
     * @param senderId the ID of the sending player
     * @param recipientId the ID of the receiving player
     */
    public Message(String content, String senderId, String recipientId) {
        this(content, senderId, recipientId, false);
    }

    /**
     * Full constructor. Private so the shutdown convention stays encapsulated:
     * regular messages use the public constructor, shutdown signals the factory.
     *
     * @param content the message content
     * @param senderId the ID of the sending player
     * @param recipientId the ID of the receiving player
     * @param isShutdownSignal true if this is a shutdown signal, false for regular message
     */
    private Message(String content, String senderId, String recipientId, boolean isShutdownSignal) {
        this.content = content;
        this.senderId = senderId;
        this.recipientId = recipientId;
        this.isShutdownSignal = isShutdownSignal;
    }

    public String getContent() {
        return content;
    }

    public String getSenderId() {
        return senderId;
    }

    public String getRecipientId() {
        return recipientId;
    }

    public boolean isShutdownSignal() {
        return isShutdownSignal;
    }

    /**
     * Factory for a graceful shutdown control signal. Keeps the shutdown
     * convention (flag + marker content) in one place instead of scattering
     * it through the protocol logic.
     *
     * @param senderId the ID of the sending player
     * @param recipientId the ID of the receiving player
     * @return a message flagged as a shutdown signal
     */
    public static Message shutdownSignal(String senderId, String recipientId) {
        return new Message("SHUTDOWN", senderId, recipientId, true);
    }

    @Override
    public String toString() {
        return "Message{" +
                "content='" + content + '\'' +
                ", from='" + senderId + '\'' +
                ", to='" + recipientId + '\'' +
                ", shutdown=" + isShutdownSignal +
                '}';
    }
}
