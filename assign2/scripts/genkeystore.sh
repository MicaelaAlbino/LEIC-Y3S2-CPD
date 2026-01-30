#!/bin/bash

if [ $# -ne 2 ]; then
    echo "Usage: $0 <uuid> <username>"
    exit 1
fi

mkdir -p ssl/clients

UUID=$1
USERNAME=$2
KEYSTORE="ssl/clients/client_${UUID}.keys"
CERTFILE="ssl/clients/client_${UUID}.cert"
TRUSTSTORE="ssl/truststore"
STOREPASS="123456"

echo "[INFO] Creating cert for $USERNAME (UUID: $UUID)"

# Step 1: Generate keypair
keytool -genkeypair \
  -alias $UUID \
  -dname "CN=$UUID, OU=CPD, O=FEUP, L=Porto, C=PT" \
  -keyalg RSA \
  -keystore $KEYSTORE \
  -storetype PKCS12 \
  -storepass $STOREPASS \
  -keypass $STOREPASS \
  -validity 365 \
  -startdate "2025/01/01 00:00:00" \
  -noprompt

# Step 2: Export certificate
keytool -export \
  -alias $UUID \
  -keystore $KEYSTORE \
  -storepass $STOREPASS \
  -rfc -file $CERTFILE

# Step 3: Import to truststore
keytool -import \
  -alias $UUID \
  -file $CERTFILE \
  -keystore $TRUSTSTORE \
  -storepass $STOREPASS \
  -noprompt

echo "[SUCCESS] Certificate created and added to $TRUSTSTORE"
