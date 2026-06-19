#!/bin/bash
# Script to run the socket communication demo - Server side (Modus 7)
# PlayerB runs as a server process, listening on port 9999

cd "$(dirname "$0")/.."

echo "Building project..."
mvn clean compile

if [ $? -ne 0 ]; then
    echo "Build failed!"
    exit 1
fi

echo ""
echo "Starting Socket Server (PlayerB - Responder)..."
echo "Listening on localhost:9999"
echo ""

mvn exec:java -Dexec.mainClass="de.example.player.socket.SocketMainServer"
