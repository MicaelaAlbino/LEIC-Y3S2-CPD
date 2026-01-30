#!/bin/bash

KEYSTORE="ssl/server.keys"
TRUSTSTORE="ssl/truststore"
STOREPASS="123456"

mkdir -p ssl

echo "\e[34m[INFO]\e[0m Generating server keystore..."

# Step 1: Generate keypair
keytool -genkeypair \
  -alias servercert \
  -dname "CN=localhost, OU=CPD, O=FEUP, L=Porto, C=PT" \
  -keyalg RSA \
  -keystore $KEYSTORE \
  -storepass $STOREPASS \
  -keypass $STOREPASS \
  -validity 365 \
  -startdate "2025/01/01 00:00:00" \
  -noprompt

# Step 2: Export certificate
keytool -export \
  -alias servercert \
  -keystore $KEYSTORE \
  -storepass $STOREPASS \
  -rfc -file ssl/server.cert

# Step 3: Import into truststore
keytool -import \
  -alias servercert \
  -file ssl/server.cert \
  -keystore $TRUSTSTORE \
  -storepass $STOREPASS \
  -noprompt

echo "\e[32m[SUCCESS]\e[0m Server certificate ready and added to truststore."
