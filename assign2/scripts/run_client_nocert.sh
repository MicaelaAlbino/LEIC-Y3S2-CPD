#!/bin/sh

if [ $# -ne 2 ] ; then
    echo "usage $0 <hostname> <port_no>"
    exit 1
fi

java -cp bin -Djavax.net.ssl.trustStore=ssl/truststore -Djavax.net.ssl.trustStorePassword="123456" Client $1 $2
