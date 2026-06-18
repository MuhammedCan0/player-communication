package de.example.player.inprocess;

import de.example.player.common.Message;
import de.example.player.common.MessageChannel;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * In-process message channel using separate bidirectional queues.
 * 
 * Responsibility: Implement MessageChannel for communication between two players
 * running in the same JVM. Uses TWO separate LinkedBlockingQueues for each direction:
 * - sendQueue: messages this channel sends (written to by this player)
 * - receiveQueue: messages this channel receives (read from by this player)
 * 
 * This design ensures clean separation: each player has its own send and receive paths,
 * making the data flow explicit and deadlock-free. The queues are thread-safe and
 * block until messages are available.
 */
public class InProcessChannel implements MessageChannel {
    private final LinkedBlockingQueue<Message> sendQueue;
    private final LinkedBlockingQueue<Message> receiveQueue;
    private volatile boolean isOpen;

    /**
     * Creates an InProcessChannel with separate send and receive queues.
     * 
     * @param sendQueue the queue where this player sends messages (fed to other player's receiveQueue)
     * @param receiveQueue the queue where this player receives messages (fed from other player's sendQueue)
     */
    public InProcessChannel(LinkedBlockingQueue<Message> sendQueue, LinkedBlockingQueue<Message> receiveQueue) {
        this.sendQueue = sendQueue;
        this.receiveQueue = receiveQueue;
        this.isOpen = true;
    }

    /**
     * Send a message by putting it on the send queue.
     */
    @Override
    public void send(Message message) throws Exception {
        if (!isOpen) {
            throw new IllegalStateException("Channel is closed");
        }
        sendQueue.put(message);
    }

    /**
     * Receive a message by taking it from the receive queue.
     * Blocks until a message is available.
     */
    @Override
    public Message receive() throws Exception {
        if (!isOpen) {
            throw new IllegalStateException("Channel is closed");
        }
        return receiveQueue.take();
    }

    /**
     * Close the channel (marks as closed, queues are automatically garbage collected).
     */
    @Override
    public void close() {
        isOpen = false;
    }

    /**
     * Check if the channel is still operational.
     */
    @Override
    public boolean isOpen() {
        return isOpen;
    }
}
