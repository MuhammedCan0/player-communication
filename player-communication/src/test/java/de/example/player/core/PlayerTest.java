package de.example.player.core;

import de.example.player.common.Message;
import de.example.player.common.MessageChannel;
import de.example.player.inprocess.InProcessChannel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the player communication protocol using lightweight in-memory channels,
 * independent of any transport (no threads or sockets needed for the unit cases).
 */
class PlayerTest {

    private static final String A = "PlayerA";
    private static final String B = "PlayerB";

    /**
     * The responder must reply with the received message concatenated with its own
     * send counter, and stop when it gets a shutdown signal.
     */
    @Test
    void responderEchoesReceivedMessageWithItsOwnCounter() {
        ScriptedChannel channel = new ScriptedChannel();
        channel.queueIncoming(new Message("hello", A, B));
        channel.queueIncoming(Message.shutdownSignal(A, B));

        new Player(B, A, channel, false).run();

        assertEquals(1, channel.sent.size(), "responder should answer exactly the one data message");
        assertEquals("hello [PlayerB:1]", channel.sent.get(0).getContent());
        assertFalse(channel.sent.get(0).isShutdownSignal());
    }

    /**
     * The initiator must send 10 messages, receive 10 replies, grow the message on each
     * exchange, and finish by sending a single graceful shutdown signal.
     */
    @Test
    void initiatorStopsAfterTenExchangesAndSendsShutdown() {
        SimulatedResponderChannel channel = new SimulatedResponderChannel();

        new Player(A, B, channel, true).run();

        List<Message> data = channel.dataMessages();
        assertEquals(10, data.size(), "initiator should send exactly 10 data messages");
        assertEquals(1, channel.shutdownCount(), "initiator should send exactly one shutdown signal");
        assertTrue(channel.sent.get(channel.sent.size() - 1).isShutdownSignal(),
                "the very last message must be the shutdown signal");

        // The 10th data message is the fully grown conversation.
        assertEquals(expectedGrownMessage(10), data.get(9).getContent());
    }

    /**
     * End-to-end through the real InProcessChannel and two threads (Modus 5):
     * both players must terminate gracefully with 10 messages each way.
     */
    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void initiatorAndResponderCompleteEndToEnd() throws InterruptedException {
        LinkedBlockingQueue<Message> aToB = new LinkedBlockingQueue<>();
        LinkedBlockingQueue<Message> bToA = new LinkedBlockingQueue<>();

        CountingChannel channelA = new CountingChannel(new InProcessChannel(aToB, bToA));
        InProcessChannel channelB = new InProcessChannel(bToA, aToB);

        Thread threadA = new Thread(new Player(A, B, channelA, true), "PlayerA");
        Thread threadB = new Thread(new Player(B, A, channelB, false), "PlayerB");
        threadA.start();
        threadB.start();
        threadA.join(5000);
        threadB.join(5000);

        assertFalse(threadA.isAlive(), "initiator thread must finish");
        assertFalse(threadB.isAlive(), "responder thread must finish");
        assertEquals(10, channelA.dataSent, "initiator must send 10 data messages");
        assertEquals(10, channelA.dataReceived, "initiator must receive 10 data messages");
    }

    /** Expected fully concatenated content after {@code rounds} initiator sends. */
    private static String expectedGrownMessage(int rounds) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= rounds; i++) {
            if (i > 1) {
                sb.append(" [PlayerB:").append(i - 1).append("]");
            }
            sb.append(i == 1 ? "" : " ").append("[PlayerA:").append(i).append("]");
        }
        return sb.toString();
    }

    // --- Test doubles -------------------------------------------------------

    /** Records sent messages and replays a scripted queue of incoming messages. */
    private static final class ScriptedChannel implements MessageChannel {
        final List<Message> sent = new ArrayList<>();
        private final LinkedBlockingQueue<Message> incoming = new LinkedBlockingQueue<>();
        private boolean open = true;

        void queueIncoming(Message message) {
            incoming.add(message);
        }

        @Override public void send(Message message) {
            sent.add(message);
        }

        @Override public Message receive() throws Exception {
            return incoming.take();
        }

        @Override public void close() {
            open = false;
        }

        @Override public boolean isOpen() {
            return open;
        }
    }

    /** Simulates the responder: every receive() echoes the last sent message plus B's counter. */
    private static final class SimulatedResponderChannel implements MessageChannel {
        final List<Message> sent = new ArrayList<>();
        private int responderCounter = 0;
        private boolean open = true;

        List<Message> dataMessages() {
            List<Message> data = new ArrayList<>();
            for (Message m : sent) {
                if (!m.isShutdownSignal()) {
                    data.add(m);
                }
            }
            return data;
        }

        long shutdownCount() {
            return sent.stream().filter(Message::isShutdownSignal).count();
        }

        @Override public void send(Message message) {
            sent.add(message);
        }

        @Override public Message receive() {
            Message last = sent.get(sent.size() - 1);
            responderCounter++;
            String content = last.getContent() + " [PlayerB:" + responderCounter + "]";
            return new Message(content, B, A);
        }

        @Override public void close() {
            open = false;
        }

        @Override public boolean isOpen() {
            return open;
        }
    }

    /** Decorates a channel and counts the data (non-shutdown) messages flowing through it. */
    private static final class CountingChannel implements MessageChannel {
        private final MessageChannel delegate;
        volatile int dataSent = 0;
        volatile int dataReceived = 0;

        CountingChannel(MessageChannel delegate) {
            this.delegate = delegate;
        }

        @Override public void send(Message message) throws Exception {
            if (!message.isShutdownSignal()) {
                dataSent++;
            }
            delegate.send(message);
        }

        @Override public Message receive() throws Exception {
            Message message = delegate.receive();
            if (!message.isShutdownSignal()) {
                dataReceived++;
            }
            return message;
        }

        @Override public void close() {
            delegate.close();
        }

        @Override public boolean isOpen() {
            return delegate.isOpen();
        }
    }
}
