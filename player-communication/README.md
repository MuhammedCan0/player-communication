# Player Communication System

A pure Java implementation demonstrating inter-process player communication. The system supports two modes:

- **Modus 5 (In-Process)**: Two players communicate within the same JVM using thread-safe queues
- **Modus 7 (Socket-Based)**: Two players communicate across separate JVM processes via TCP sockets

## Project Structure

```
player-communication/
├── src/main/java/de/example/player/
│   ├── common/
│   │   ├── Message.java           (Serializable message data model)
│   │   └── MessageChannel.java    (Abstract communication interface)
│   ├── core/
│   │   ├── Player.java            (Core communication protocol logic)
│   │   └── InProcessMain.java     (In-process entry point)
│   ├── inprocess/
│   │   └── InProcessChannel.java  (In-process implementation using queues)
│   └── socket/
│       ├── SocketChannel.java     (Socket implementation)
│       ├── SocketMainServer.java  (Server entry point - PlayerB)
│       └── SocketMainClient.java  (Client entry point - PlayerA)
├── src/test/java/de/example/player/
│   └── core/
│       └── PlayerTest.java        (Protocol unit & integration tests)
├── scripts/
│   ├── run-inprocess.sh          (Run Modus 5)
│   ├── run-socket-server.sh      (Run Modus 7 server)
│   └── run-socket-client.sh      (Run Modus 7 client)
└── pom.xml                        (Maven configuration)
```

## Prerequisites

- Java 11 or later
- Maven 3.6 or later
- Bash shell (for Unix/Linux/macOS) or PowerShell (for Windows)

## Building

```bash
mvn clean compile
```

## Testing

```bash
mvn test
```

`PlayerTest` verifies the protocol independently of any transport, using lightweight
in-memory channel test doubles:
- the responder echoes the received message concatenated with its own counter;
- the initiator stops after sending 10 and receiving 10, then sends one shutdown signal;
- an end-to-end run through the real `InProcessChannel` (two threads) completes gracefully
  with 10 messages each way.

JUnit 5 is a **test-scoped** dependency only — it is never bundled into the artifact,
so the production code stays pure Java.

## Running

### Modus 5: In-Process Communication

Both players run in the same JVM process:

```bash
./scripts/run-inprocess.sh
```

### Modus 7: Socket-Based Communication (Separate Processes)

**Terminal 1 - Start the server (PlayerB - Responder):**
```bash
./scripts/run-socket-server.sh
```

**Terminal 2 - Start the client (PlayerA - Initiator):**
```bash
./scripts/run-socket-client.sh
```

## Communication Protocol

Per the task rule, **every** player that receives a message sends back the received
message concatenated with its own send counter. The message therefore grows with each
exchange:

1. **PlayerA (Initiator)** sends the first message: `"[PlayerA:1]"`
2. **PlayerB (Responder)** receives and responds with: `"[PlayerA:1] [PlayerB:1]"`
3. **PlayerA** receives and responds with: `"[PlayerA:1] [PlayerB:1] [PlayerA:2]"`
4. Process repeats until PlayerA has **sent 10 AND received 10** messages
5. **Graceful shutdown**: PlayerA sends a shutdown signal, both players close cleanly

## Class Responsibilities

### Message
Encapsulates message data (content, sender, recipient, shutdown flag). Serializable for cross-JVM transport.

### MessageChannel
Abstract interface defining `send()`, `receive()`, `close()`, and `isOpen()`. Allows different transport implementations without affecting Player logic.

### Player
Implements the communication protocol:
- Maintains its own sent and received message counters
- Enforces initiator vs. responder roles
- Manages the complete lifecycle with graceful shutdown
- Transport-agnostic (works with any MessageChannel)

### InProcessChannel
Bidirectional queue-based transport using two separate `LinkedBlockingQueue`s:
- One queue for A→B, one for B→A
- Thread-safe, blocking reads/writes
- No contention or deadlock risk

### SocketChannel
Socket-based transport wrapping a `java.net.Socket`:
- Uses `ObjectOutputStream`/`ObjectInputStream` for serialization
- Synchronized send operations for thread safety
- Handles connection lifecycle

### InProcessMain
Sets up in-process communication:
- Creates two players with swapped queue assignments
- Runs both players in separate threads
- Waits for graceful completion

### SocketMainServer (PlayerB)
- Opens `ServerSocket` on port 9999
- Accepts incoming connection from client
- Runs PlayerB as responder

### SocketMainClient (PlayerA)
- Connects to localhost:9999 with retry logic
- Runs PlayerA as initiator
- Allows server to start first without timing issues

## Design Principles

- **Pure Java**: No external frameworks (Spring, etc.)
- **Clean Architecture**: Clear separation of concerns via MessageChannel interface
- **Strategy Pattern**: Transport mechanism is pluggable
- **Thread Safety**: Queue-based and synchronized operations
- **Graceful Shutdown**: Explicit shutdown signals, resource cleanup
- **Source Code Only**: No pre-compiled JARs in archive

## Notes

- Default Java serialization is used (no custom protocols)
- Message counter is per-player
- Stop condition: Initiator sends 10 and receives 10 messages
- Socket communication uses localhost for simplicity
