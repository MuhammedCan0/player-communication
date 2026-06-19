#!/bin/bash
# Script to run the socket communication demo - Client side (Modus 7)
# PlayerA runs as a client process, connects to server on localhost:9999

cd "$(dirname "$0")/.."

echo "Building project..."
mvn clean compile

if [ $? -ne 0 ]; then
    echo "Build failed!"
    exit 1
fi

echo ""
echo "Starting Socket Client (PlayerA - Initiator)..."
echo "Connecting to localhost:9999 (make sure server is running)"
echo ""

mvn exec:java -Dexec.mainClass="de.example.player.socket.SocketMainClient"
