package de.example.player.core;

import de.example.player.common.Message;
import de.example.player.common.MessageChannel;

/**
 * Represents a player in the communication system.
 * 
 * Responsibility: Encapsulate all player behavior including:
 * - Maintaining individual message counters for the conversation
 * - Implementing the communication protocol (initiator vs. responder roles)
 * - Managing the complete message exchange lifecycle with graceful shutdown
 * - Being completely INDEPENDENT of the underlying transport mechanism (in-process or sockets)
 * 
 * The Player knows ONLY about the MessageChannel interface, never about concrete implementations.
 * This ensures maximum flexibility: the same Player logic works identically in Modus 5 (same JVM)
 * and Modus 7 (separate processes).
 */
public class Player implements Runnable {
    private final String playerId;
    private final MessageChannel channel;
    private int messageCounter;
    private int receivedMessageCount;
    private static final int STOP_THRESHOLD = 10;
    private final boolean isInitiator;
    private volatile boolean shouldShutdown;

    /**
     * Creates a new Player.
     *
     * @param playerId the unique identifier for this player (e.g., "PlayerA")
     * @param channel the communication channel for sending/receiving messages
     * @param isInitiator true if this player should initiate the conversation, false if responder
     */
    public Player(String playerId, MessageChannel channel, boolean isInitiator) {
        this.playerId = playerId;
        this.channel = channel;
        this.messageCounter = 0;
        this.receivedMessageCount = 0;
        this.isInitiator = isInitiator;
        this.shouldShutdown = false;
    }

    /**
     * Main execution loop. Runs as a separate thread or process.
     */
    @Override
    public void run() {
        try {
            if (isInitiator) {
                runAsInitiator();
            } else {
                runAsResponder();
            }
        } catch (Exception e) {
            System.err.println("[" + playerId + "] ERROR: " + e.getMessage());
            e.printStackTrace();
        } finally {
            channel.close();
            System.out.println("[" + playerId + "] Shutdown complete");
        }
    }

    /**
     * Initiator logic: sends first message, then alternates between receiving and sending
     * until 10 messages are sent AND 10 are received, then gracefully shuts down.
     */
    private void runAsInitiator() throws Exception {
        System.out.println("[" + playerId + "] Starting as INITIATOR");

        while (receivedMessageCount < STOP_THRESHOLD) {
            // SEND: initiator always sends first in each round
            messageCounter++;
            String content = "Message [" + playerId + ":" + messageCounter + "]";
            Message msg = new Message(content, playerId, getOtherId());
            channel.send(msg);
            System.out.println("[" + playerId + "] SENT: " + content);

            // RECEIVE: wait for response
            Message receivedMsg = channel.receive();
            
            // Check for shutdown signal from responder (should not happen in normal flow)
            if (receivedMsg.isShutdownSignal()) {
                System.out.println("[" + playerId + "] Received shutdown signal from responder");
                break;
            }

            receivedMessageCount++;
            System.out.println("[" + playerId + "] RECEIVED: " + receivedMsg.getContent());

            // Check stop condition
            if (receivedMessageCount >= STOP_THRESHOLD) {
                System.out.println("[" + playerId + "] Stop condition reached (10 sent, 10 received)");
                break;
            }
        }

        // Send graceful shutdown signal to responder
        System.out.println("[" + playerId + "] Initiating graceful shutdown...");
        Message shutdownMsg = new Message("SHUTDOWN", playerId, getOtherId(), true);
        channel.send(shutdownMsg);
    }

    /**
     * Responder logic: receives messages and responds with concatenated content + counter.
     * Continues until shutdown signal is received from initiator.
     */
    private void runAsResponder() throws Exception {
        System.out.println("[" + playerId + "] Starting as RESPONDER");

        while (!shouldShutdown && channel.isOpen()) {
            try {
                // RECEIVE: wait for message from initiator
                Message receivedMsg = channel.receive();

                // Check for shutdown signal
                if (receivedMsg.isShutdownSignal()) {
                    System.out.println("[" + playerId + "] Received shutdown signal from initiator");
                    shouldShutdown = true;
                    break;
                }

                receivedMessageCount++;
                System.out.println("[" + playerId + "] RECEIVED: " + receivedMsg.getContent());

                // SEND: respond with concatenated content + own counter
                messageCounter++;
                String responseContent = receivedMsg.getContent() + " [" + playerId + ":" + messageCounter + "]";
                Message response = new Message(responseContent, playerId, receivedMsg.getSenderId());
                channel.send(response);
                System.out.println("[" + playerId + "] SENT: " + responseContent);

            } catch (Exception e) {
                // Channel might be closed or interrupted
                if (channel.isOpen()) {
                    throw e;
                }
                break;
            }
        }
    }

    /**
     * Get the ID of the other player in this two-player system.
     */
    private String getOtherId() {
        return playerId.equals("PlayerA") ? "PlayerB" : "PlayerA";
    }

    /**
     * Gracefully request shutdown.
     */
    public void shutdown() {
        shouldShutdown = true;
    }

    // Accessors for testing/monitoring
    public String getPlayerId() {
        return playerId;
    }

    public int getMessageCount() {
        return messageCounter;
    }

    public int getReceivedCount() {
        return receivedMessageCount;
    }
}
