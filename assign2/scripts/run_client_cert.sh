#!/bin/sh

if [ $# -ne 3 ]; then
    echo "Usage: $0 <uuid> <hostname> <port_no>"
    exit 1
fi

UUID=$1
HOST=$2
PORT=$3

KEYSTORE="ssl/clients/client_${UUID}.keys"

java -cp bin \
  -Djavax.net.ssl.keyStore=$KEYSTORE \
  -Djavax.net.ssl.keyStorePassword=123456 \
  -Djavax.net.ssl.keyStoreType=PKCS12 \
  -Djavax.net.ssl.trustStore=ssl/truststore \
  -Djavax.net.ssl.trustStorePassword=123456 \
  Client $HOST $PORT
