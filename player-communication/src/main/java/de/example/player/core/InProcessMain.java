package de.example.player.core;

import de.example.player.common.Message;
import de.example.player.inprocess.InProcessChannel;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Entry point for in-process communication (Modus 5).
 * 
 * Responsibility: Set up two players running in the same JVM, connected via
 * LinkedBlockingQueues. Creates the queues, wires them with swapped direction
 * for each player, instantiates both players, and manages their threads.
 * Demonstrates how different transports (in-process vs. sockets) are transparent
 * to the Player class thanks to the MessageChannel abstraction.
 */
public class InProcessMain {

    public static void main(String[] args) {
        System.out.println("=== In-Process Communication Demo (Modus 5) ===");
        System.out.println("Two players in the same JVM with separate queues.");
        System.out.println();

        // Create the two separate queues for bidirectional communication
        LinkedBlockingQueue<Message> queueAtoB = new LinkedBlockingQueue<>();
        LinkedBlockingQueue<Message> queueBtoA = new LinkedBlockingQueue<>();

        // PlayerA (Initiator):
        // - sends to queueAtoB (sendQueue)
        // - receives from queueBtoA (receiveQueue)
        InProcessChannel channelA = new InProcessChannel(queueAtoB, queueBtoA);
        Player playerA = new Player("PlayerA", "PlayerB", channelA, true);

        // PlayerB (Responder):
        // - sends to queueBtoA (sendQueue) -- QUEUES ARE SWAPPED
        // - receives from queueAtoB (receiveQueue) -- QUEUES ARE SWAPPED
        InProcessChannel channelB = new InProcessChannel(queueBtoA, queueAtoB);
        Player playerB = new Player("PlayerB", "PlayerA", channelB, false);

        // Run both players in separate threads
        Thread threadA = new Thread(playerA, "PlayerA-Thread");
        Thread threadB = new Thread(playerB, "PlayerB-Thread");

        threadA.start();
        threadB.start();

        // Wait for both players to finish
        try {
            threadA.join();
            threadB.join();
            System.out.println();
            System.out.println("=== All players finished. Program terminating. ===");
        } catch (InterruptedException e) {
            System.err.println("Main thread interrupted: " + e.getMessage());
            Thread.currentThread().interrupt();
        }
    }
}
