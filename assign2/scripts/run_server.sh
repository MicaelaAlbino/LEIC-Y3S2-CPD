#!/bin/sh

if [ $# -ne 1 ]; then
    echo "Usage: $0 <port_no>"
    exit 1
fi

KEYSTORE="ssl/server.keys"

if [ ! -f "$KEYSTORE" ]; then
    echo "\e[34m[INFO]\e[0m Server keystore not found. Generating..."
    ./scripts/genserverkeystore.sh
fi

java -cp bin Server $1
