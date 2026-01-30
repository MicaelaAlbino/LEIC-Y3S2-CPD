#!/bin/sh

if [ $# -ne 2 ] ; then
    echo "usage $0 <hostname> <port_no>"
    exit 1
fi


#java -Djavax.net.ssl.keyStore=server.keys -Djavax.net.ssl.keyStorePassword="123456" \
#	 -Djavax.net.ssl.trustStore=truststore -Djavax.net.ssl.trustStorePassword="123456" TimeClient $1

java -Djavax.net.ssl.trustStore=truststore -Djavax.net.ssl.trustStorePassword="123456" SecTimeClient $1 $2
