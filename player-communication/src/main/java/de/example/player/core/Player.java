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

    /** Stop after the initiator has sent and received this many messages. */
    private static final int STOP_THRESHOLD = 10;

    private final String playerId;
    private final String opponentId;
    private final MessageChannel channel;
    private final boolean isInitiator;

    private int sentCount;
    private int receivedCount;

    /**
     * Creates a new Player.
     *
     * @param playerId the unique identifier for this player (e.g., "PlayerA")
     * @param opponentId the identifier of the other player this one talks to
     * @param channel the communication channel for sending/receiving messages
     * @param isInitiator true if this player should initiate the conversation, false if responder
     */
    public Player(String playerId, String opponentId, MessageChannel channel, boolean isInitiator) {
        this.playerId = playerId;
        this.opponentId = opponentId;
        this.channel = channel;
        this.isInitiator = isInitiator;
    }

    /**
     * Main execution loop. Runs as a separate thread (Modus 5) or process (Modus 7).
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
            log("Shutdown complete");
        }
    }

    /**
     * Initiator logic: sends the first message, then for every reply it receives it applies
     * the protocol rule (received message concatenated with its own send counter) and sends
     * it back. Stops once it has sent AND received STOP_THRESHOLD messages, then signals a
     * graceful shutdown.
     */
    private void runAsInitiator() throws Exception {
        log("Starting as INITIATOR");

        // Content of the last message received; null until the very first message,
        // which has nothing to concatenate yet (use case step 2).
        String lastReceived = null;

        while (receivedCount < STOP_THRESHOLD) {
            sentCount++;
            String content = (lastReceived == null)
                    ? token()
                    : lastReceived + " " + token();
            channel.send(new Message(content, playerId, opponentId));
            log("SENT: " + content);

            Message reply = channel.receive();
            if (reply.isShutdownSignal()) {
                log("Received shutdown signal from responder");
                return;
            }

            receivedCount++;
            lastReceived = reply.getContent();
            log("RECEIVED: " + reply.getContent());
        }

        log("Stop condition reached (" + STOP_THRESHOLD + " sent, " + STOP_THRESHOLD + " received)");
        log("Initiating graceful shutdown...");
        channel.send(Message.shutdownSignal(playerId, opponentId));
    }

    /**
     * Responder logic: for each received message, replies with that message concatenated
     * with its own send counter. Runs until the initiator sends a shutdown signal.
     */
    private void runAsResponder() throws Exception {
        log("Starting as RESPONDER");

        while (channel.isOpen()) {
            Message received = channel.receive();
            if (received.isShutdownSignal()) {
                log("Received shutdown signal from initiator");
                return;
            }

            log("RECEIVED: " + received.getContent());
            sentCount++;
            String content = received.getContent() + " " + token();
            channel.send(new Message(content, playerId, received.getSenderId()));
            log("SENT: " + content);
        }
    }

    /** This player's contribution to the growing message: its id and current send count. */
    private String token() {
        return "[" + playerId + ":" + sentCount + "]";
    }

    private void log(String message) {
        System.out.println("[" + playerId + "] " + message);
    }
}
