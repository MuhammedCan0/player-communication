#!/bin/bash
# Script to run the in-process communication demo (Modus 5)
# Both players run in the same JVM

cd "$(dirname "$0")/.."

echo "Building project..."
mvn clean compile

if [ $? -ne 0 ]; then
    echo "Build failed!"
    exit 1
fi

echo ""
echo "Starting In-Process Demo..."
echo "This will run PlayerA (Initiator) and PlayerB (Responder) in the same JVM."
echo ""

mvn exec:java -Dexec.mainClass="de.example.player.core.InProcessMain"
